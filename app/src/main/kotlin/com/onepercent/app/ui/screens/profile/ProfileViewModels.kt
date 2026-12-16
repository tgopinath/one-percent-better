package com.onepercent.app.ui.screens.profile

import com.onepercent.app.ui.screens.avatar.AvatarData
import com.onepercent.app.ui.screens.avatar.avatarData
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.onepercent.app.data.billing.BillingRepository
import com.onepercent.app.data.billing.PlanOffer
import com.onepercent.app.data.core.TimeProvider
import com.onepercent.app.data.core.friendlyMessage
import com.onepercent.app.data.export.DataExporter
import com.onepercent.app.data.local.NotificationEntity
import com.onepercent.app.data.notifications.ReminderScheduler
import com.onepercent.app.data.prefs.NotificationPrefs
import com.onepercent.app.data.prefs.PrivacyPrefs
import com.onepercent.app.data.prefs.Settings
import com.onepercent.app.data.prefs.SettingsStore
import com.onepercent.app.data.repo.AuthRepository
import com.onepercent.app.data.repo.AuthUser
import com.onepercent.app.data.repo.GrowthRepository
import com.onepercent.app.data.repo.GrowthSnapshot
import com.onepercent.app.data.repo.NotificationRepository
import com.onepercent.app.data.sync.SyncScheduler
import com.onepercent.app.ui.common.UiState
import com.onepercent.app.ui.common.asUiState
import com.onepercent.designsystem.theme.Accent
import com.onepercent.designsystem.theme.ThemeMode
import com.onepercent.domain.model.Goal
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

data class ProfileData(val user: AuthUser?, val snapshot: GrowthSnapshot, val settings: Settings, val isPremium: Boolean)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val auth: AuthRepository,
    growth: GrowthRepository,
    private val settings: SettingsStore,
    private val reminders: ReminderScheduler,
    private val exporter: DataExporter,
    private val sync: SyncScheduler,
    @ApplicationContext private val context: Context,
    private val time: TimeProvider,
) : ViewModel() {
    val state: StateFlow<UiState<ProfileData>> = combine(auth.user, growth.snapshot, settings.settings) { u, s, prefs ->
        ProfileData(u, s, prefs, prefs.isPremium(time.now()))
    }.asUiState().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState.Loading)

    val avatar: StateFlow<AvatarData?> = avatarData(growth, settings).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val message = MutableStateFlow<String?>(null)
    val busy = MutableStateFlow(false)
    val cloud get() = auth.cloudAvailable

    fun setTheme(m: ThemeMode) = viewModelScope.launch { settings.setTheme(m) }
    fun setAccent(a: Accent) = viewModelScope.launch { settings.setAccent(a) }
    fun setCommitment(n: Int) = viewModelScope.launch { settings.setCommitment(n) }
    fun setGoals(g: Set<Goal>) = viewModelScope.launch { settings.setGoals(g) }
    fun setDebugPremium(on: Boolean) = viewModelScope.launch { settings.setDebugPremium(on) }

    fun updateNotifications(t: (NotificationPrefs) -> NotificationPrefs) = viewModelScope.launch { settings.updateNotifications(t); reminders.rescheduleAll() }
    fun updatePrivacy(t: (PrivacyPrefs) -> PrivacyPrefs) = viewModelScope.launch {
        settings.updatePrivacy(t)
        // Mark the profile dirty so the new sharing choices reach the server.
        auth.current()?.let { auth.updateProfile(it.name, it.photoPath) }
        sync.requestSync()
    }

    fun saveProfile(name: String, photo: Uri?, onDone: () -> Unit) = viewModelScope.launch {
        if (name.isBlank()) { message.value = "Name can't be empty."; return@launch }
        busy.value = true
        val path = photo?.let { copyPhoto(it) } ?: auth.current()?.photoPath
        auth.updateProfile(name, path)
        busy.value = false
        onDone()
    }

    /** Downscales the picked photo into app storage (no storage permission needed). */
    private suspend fun copyPhoto(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val bmp = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = 4 }) } ?: return@runCatching null
            val file = File(context.filesDir, "avatar.jpg")
            file.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 85, it) }
            file.absolutePath
        }.getOrNull()
    }

    suspend fun exportIntent(): Intent = exporter.export()

    fun signOut(onDone: () -> Unit) = viewModelScope.launch { auth.signOut(); onDone() }

    fun deleteAccount(onDone: () -> Unit) = viewModelScope.launch {
        busy.value = true
        auth.deleteAccount().onSuccess { onDone() }.onFailure { message.value = it.friendlyMessage() }
        busy.value = false
    }
}

@HiltViewModel
class PlansViewModel @Inject constructor(
    private val billing: BillingRepository,
    settings: SettingsStore,
    private val time: TimeProvider,
) : ViewModel() {
    val billingState = billing.state
    val outcomes = billing.outcomes
    val isPremium = combine(settings.settings, billing.state) { s, _ -> s.isPremium(time.now()) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
    val restoreMessage = MutableStateFlow<String?>(null)

    init { billing.loadOffers() }

    fun retry() = billing.loadOffers()
    fun buy(activity: Activity, offer: PlanOffer) = billing.purchase(activity, offer)
    fun restore() = viewModelScope.launch {
        restoreMessage.value = if (billing.restore()) "Your Premium subscription is restored." else "No active subscription found for this Google account."
    }
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@HiltViewModel
class NotificationCenterViewModel @Inject constructor(private val repo: NotificationRepository) : ViewModel() {
    private val limit = MutableStateFlow(30)
    val state: StateFlow<UiState<List<NotificationEntity>>> = limit.flatMapLatest { repo.page(it) }.asUiState().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState.Loading)

    fun more() { limit.value += 30 }
    fun markAllRead() = viewModelScope.launch { repo.markAllRead() }
    fun open(n: NotificationEntity) = viewModelScope.launch { repo.markRead(n.id) }
    fun clear() = viewModelScope.launch { repo.clear() }
}
