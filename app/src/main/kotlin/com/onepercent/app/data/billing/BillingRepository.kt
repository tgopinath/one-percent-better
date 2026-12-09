package com.onepercent.app.data.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.acknowledgePurchase
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import com.google.firebase.functions.FirebaseFunctions
import com.onepercent.app.data.core.FirebaseStatus
import com.onepercent.app.data.prefs.SettingsStore
import com.onepercent.domain.model.Entitlement
import com.onepercent.domain.model.Plan
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

data class PlanOffer(
    val plan: Plan,
    val productId: String,
    val offerToken: String,
    val price: String,
    val period: String,
    val details: ProductDetails,
)

data class BillingState(
    val loading: Boolean = false,
    val offers: List<PlanOffer> = emptyList(),
    val error: String? = null,
    val purchasing: Boolean = false,
)

sealed interface PurchaseOutcome {
    data class Success(val plan: Plan) : PurchaseOutcome
    data object Pending : PurchaseOutcome
    data object Cancelled : PurchaseOutcome
    data class Failed(val message: String) : PurchaseOutcome
}

/**
 * Google Play Billing for the monthly and annual Premium subscriptions.
 * With Firebase configured, every purchase is verified server-side by the `verifyPurchase`
 * Cloud Function (Google Play Developer API) before Premium unlocks across devices.
 */
@Singleton
class BillingRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settings: SettingsStore,
    private val firebase: FirebaseStatus,
) : PurchasesUpdatedListener {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow(BillingState())
    val state: StateFlow<BillingState> = _state
    private val _outcomes = MutableSharedFlow<PurchaseOutcome>(extraBufferCapacity = 4)
    val outcomes: SharedFlow<PurchaseOutcome> = _outcomes

    private val client: BillingClient = BillingClient.newBuilder(context)
        .setListener(this)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    private suspend fun connect(): Boolean {
        if (client.isReady) return true
        return suspendCancellableCoroutine { cont ->
            client.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    if (cont.isActive) cont.resume(result.responseCode == BillingClient.BillingResponseCode.OK)
                }
                override fun onBillingServiceDisconnected() {
                    if (cont.isActive) cont.resume(false)
                }
            })
        }
    }

    fun loadOffers() = scope.launch {
        _state.update { it.copy(loading = true, error = null) }
        if (!connect()) {
            _state.update { it.copy(loading = false, error = "Google Play isn't available on this device right now.") }
            return@launch
        }
        val params = QueryProductDetailsParams.newBuilder().setProductList(
            PRODUCTS.keys.map { QueryProductDetailsParams.Product.newBuilder().setProductId(it).setProductType(BillingClient.ProductType.SUBS).build() },
        ).build()
        val result = client.queryProductDetails(params)
        val offers = result.productDetailsList.orEmpty().mapNotNull { pd ->
            val offer = pd.subscriptionOfferDetails?.minByOrNull { o -> o.pricingPhases.pricingPhaseList.size } ?: return@mapNotNull null
            val phase = offer.pricingPhases.pricingPhaseList.last()
            PlanOffer(PRODUCTS.getValue(pd.productId), pd.productId, offer.offerToken, phase.formattedPrice, phase.billingPeriod, pd)
        }.sortedBy { it.plan.ordinal }
        _state.update {
            it.copy(
                loading = false,
                offers = offers,
                error = if (offers.isEmpty()) "Plans aren't available yet. The subscriptions must be set up in Google Play Console (see docs/SETUP.md)." else null,
            )
        }
    }

    fun purchase(activity: Activity, offer: PlanOffer) {
        val params = BillingFlowParams.newBuilder().setProductDetailsParamsList(
            listOf(BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(offer.details).setOfferToken(offer.offerToken).build()),
        ).build()
        _state.update { it.copy(purchasing = true) }
        val r = client.launchBillingFlow(activity, params)
        if (r.responseCode != BillingClient.BillingResponseCode.OK) {
            _state.update { it.copy(purchasing = false) }
            _outcomes.tryEmit(PurchaseOutcome.Failed(r.debugMessage.ifBlank { "Couldn't start the purchase." }))
        }
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        _state.update { it.copy(purchasing = false) }
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> purchases.orEmpty().forEach { scope.launch { handle(it, announce = true) } }
            BillingClient.BillingResponseCode.USER_CANCELED -> _outcomes.tryEmit(PurchaseOutcome.Cancelled)
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> scope.launch { restore() }
            else -> _outcomes.tryEmit(PurchaseOutcome.Failed(result.debugMessage.ifBlank { "The purchase didn't go through." }))
        }
    }

    /** Re-reads active subscriptions from Google Play. Called at start-up and from "Restore purchases". */
    suspend fun restore(): Boolean {
        if (!connect()) return false
        val res = client.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build())
        val active = res.purchasesList.filter { it.purchaseState == Purchase.PurchaseState.PURCHASED }
        if (active.isEmpty()) {
            if (!settings.current().entitlement.serverVerified) settings.setEntitlement(Entitlement())
            return false
        }
        active.forEach { handle(it, announce = false) }
        return true
    }

    private suspend fun handle(p: Purchase, announce: Boolean) {
        if (p.purchaseState == Purchase.PurchaseState.PENDING) { if (announce) _outcomes.tryEmit(PurchaseOutcome.Pending); return }
        if (p.purchaseState != Purchase.PurchaseState.PURCHASED) return
        val plan = p.products.firstNotNullOfOrNull { PRODUCTS[it] } ?: return
        if (firebase.isConfigured) {
            // Server verifies with Google Play, acknowledges and writes entitlements/{uid}.
            val ok = runCatching {
                FirebaseFunctions.getInstance().getHttpsCallable("verifyPurchase")
                    .call(mapOf("purchaseToken" to p.purchaseToken, "productId" to p.products.first())).await()
            }.isSuccess
            if (!ok) { if (announce) _outcomes.tryEmit(PurchaseOutcome.Failed("We couldn't confirm the purchase yet. It will retry automatically.")); return }
            settings.setEntitlement(Entitlement(plan, null, serverVerified = true))
        } else {
            if (!p.isAcknowledged) client.acknowledgePurchase(AcknowledgePurchaseParams.newBuilder().setPurchaseToken(p.purchaseToken).build())
            settings.setEntitlement(Entitlement(plan, null, serverVerified = false))
        }
        if (announce) _outcomes.tryEmit(PurchaseOutcome.Success(plan))
    }

    companion object {
        /** Product ids to create in Play Console → Monetize → Subscriptions. */
        val PRODUCTS = mapOf("premium_monthly" to Plan.MONTHLY, "premium_annual" to Plan.ANNUAL)
    }
}
