package com.onepercent.app.ui.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.onepercent.app.data.billing.BillingRepository
import com.onepercent.app.data.core.TimeProvider
import com.onepercent.app.data.export.ShareCard
import com.onepercent.app.data.export.ShareCardRenderer
import com.onepercent.app.data.prefs.Settings
import com.onepercent.app.data.prefs.SettingsStore
import com.onepercent.app.data.repo.AuthRepository
import com.onepercent.app.data.repo.Celebration
import com.onepercent.app.data.repo.GrowthEngine
import com.onepercent.app.data.repo.NotificationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class Session { LOADING, SIGNED_OUT, ONBOARDING, READY }

@HiltViewModel
class AppViewModel @Inject constructor(
    auth: AuthRepository,
    private val settingsStore: SettingsStore,
    growth: GrowthEngine,
    notifications: NotificationRepository,
    private val billing: BillingRepository,
    private val shareCards: ShareCardRenderer,
    private val time: TimeProvider,
) : ViewModel() {

    val settings: StateFlow<Settings?> = settingsStore.settings.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val session: StateFlow<Session> = combine(auth.user, settingsStore.settings) { user, s ->
        when {
            user == null -> Session.SIGNED_OUT
            !s.onboardingDone -> Session.ONBOARDING
            else -> Session.READY
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, Session.LOADING)

    val isPremium: StateFlow<Boolean> = settingsStore.settings.map { it.isPremium(time.now()) }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val unread: StateFlow<Int> = notifications.unread.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _celebration = MutableStateFlow<Celebration?>(null)
    val celebration: StateFlow<Celebration?> = _celebration

    init {
        viewModelScope.launch { growth.celebrations.collect { _celebration.value = it } }
        // Keep Premium in sync with Google Play (also restores on a new install).
        viewModelScope.launch { runCatching { billing.restore() } }
    }

    fun dismissCelebration() { _celebration.value = null }

    fun setInvite(code: String) = viewModelScope.launch { settingsStore.setPendingInvite(code) }

    suspend fun shareIntent(card: ShareCard) = shareCards.share(card)
}
