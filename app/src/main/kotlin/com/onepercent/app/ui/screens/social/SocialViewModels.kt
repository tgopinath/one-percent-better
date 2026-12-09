package com.onepercent.app.ui.screens.social

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.onepercent.app.data.core.friendlyMessage
import com.onepercent.app.data.prefs.SettingsStore
import com.onepercent.app.data.social.Friendship
import com.onepercent.app.data.social.Group
import com.onepercent.app.data.social.LeaderboardRow
import com.onepercent.app.data.social.PublicProfile
import com.onepercent.app.data.social.SocialRepository
import com.onepercent.app.ui.common.UiState
import com.onepercent.app.ui.navigation.FriendProfileRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FriendItem(val friendship: Friendship, val profile: PublicProfile?)

@HiltViewModel
class FriendsViewModel @Inject constructor(private val social: SocialRepository, private val settings: SettingsStore) : ViewModel() {
    val available = social.available
    val myCode = MutableStateFlow<String?>(null)
    val message = MutableStateFlow<String?>(null)
    val busy = MutableStateFlow(false)
    val codeInput = MutableStateFlow("")

    val friends: StateFlow<UiState<List<FriendItem>>> = social.friendships()
        .map<List<Friendship>, UiState<List<FriendItem>>> { list -> UiState.Ready(list.map { FriendItem(it, runCatching { social.profile(it.otherUid) }.getOrNull()) }) }
        .onStart { emit(UiState.Loading) }
        .catch { emit(UiState.Error(it.friendlyMessage())) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState.Loading)

    init {
        if (available) viewModelScope.launch {
            myCode.value = runCatching { social.myFriendCode() }.getOrNull()
            settings.current().pendingInvite?.let { codeInput.value = it; settings.setPendingInvite(null) }
        }
    }

    private fun act(success: String, block: suspend () -> Unit) = viewModelScope.launch {
        busy.value = true
        message.value = runCatching { block() }.fold({ success }, { it.friendlyMessage() })
        busy.value = false
    }

    fun send() { val code = codeInput.value; if (code.isNotBlank()) act("Friend request sent.") { social.sendRequest(code); codeInput.value = "" } }
    fun respond(id: String, accept: Boolean) = act(if (accept) "You're now friends." else "Request declined.") { social.respond(id, accept) }
}

@HiltViewModel
class FriendProfileViewModel @Inject constructor(handle: SavedStateHandle, private val social: SocialRepository) : ViewModel() {
    private val uid = handle.toRoute<FriendProfileRoute>().uid
    val state = MutableStateFlow<UiState<PublicProfile?>>(UiState.Loading)
    val message = MutableStateFlow<String?>(null)
    private var friendshipId: String? = null

    init { load() }

    fun load() = viewModelScope.launch {
        state.value = UiState.Loading
        state.value = runCatching { social.profile(uid) }.fold({ UiState.Ready(it) }, { UiState.Error(it.friendlyMessage()) })
        social.friendships().collect { list -> friendshipId = list.firstOrNull { it.otherUid == uid }?.id }
    }

    fun remove(onDone: () -> Unit) = viewModelScope.launch { friendshipId?.let { runCatching { social.removeFriend(it) } }; onDone() }
    fun block(onDone: () -> Unit) = viewModelScope.launch { runCatching { social.block(uid) }.onSuccess { onDone() }.onFailure { message.value = it.friendlyMessage() } }
    fun report(reason: String) = viewModelScope.launch { message.value = runCatching { social.report(uid, reason) }.fold({ "Thanks. Our team will review this report." }, { it.friendlyMessage() }) }
}

@HiltViewModel
class GroupsViewModel @Inject constructor(private val social: SocialRepository) : ViewModel() {
    val available = social.available
    val myUid = social.myUid
    val message = MutableStateFlow<String?>(null)
    val groups: StateFlow<UiState<List<Group>>> = social.groups()
        .map<List<Group>, UiState<List<Group>>> { UiState.Ready(it) }
        .onStart { emit(UiState.Loading) }
        .catch { emit(UiState.Error(it.friendlyMessage())) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState.Loading)

    fun create(name: String) = viewModelScope.launch { message.value = runCatching { social.createGroup(name) }.fold({ "Group created. Share its code to invite people." }, { it.friendlyMessage() }) }
    fun join(code: String) = viewModelScope.launch { message.value = runCatching { social.joinGroup(code) }.fold({ "You joined the group." }, { it.friendlyMessage() }) }
    fun leave(id: String) = viewModelScope.launch { message.value = runCatching { social.leaveGroup(id) }.fold({ "You left the group." }, { it.friendlyMessage() }) }
}

@HiltViewModel
class LeaderboardViewModel @Inject constructor(private val social: SocialRepository) : ViewModel() {
    val available = social.available
    val groupId = MutableStateFlow<String?>(null)
    val groups = social.groups().catch { emit(emptyList()) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val state = MutableStateFlow<UiState<List<LeaderboardRow>>>(UiState.Loading)

    init { refresh() }

    fun select(id: String?) { groupId.value = id; refresh() }

    fun refresh() = viewModelScope.launch {
        if (!available) { state.value = UiState.Ready(emptyList()); return@launch }
        state.value = UiState.Loading
        state.value = runCatching { social.leaderboard(groupId.value) }.fold({ UiState.Ready(it) }, { UiState.Error(it.friendlyMessage()) })
    }
}
