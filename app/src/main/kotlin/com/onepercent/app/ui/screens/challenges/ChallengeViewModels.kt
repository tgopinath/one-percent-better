package com.onepercent.app.ui.screens.challenges

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.onepercent.app.data.core.TimeProvider
import com.onepercent.app.data.prefs.SettingsStore
import com.onepercent.app.data.repo.ChallengeRepository
import com.onepercent.app.data.repo.TodayChallenge
import com.onepercent.app.ui.common.UiState
import com.onepercent.app.ui.common.asUiState
import com.onepercent.app.ui.navigation.ChallengeDetailRoute
import com.onepercent.domain.logic.ChallengeSelector
import com.onepercent.domain.model.Challenge
import com.onepercent.domain.model.ChallengeCategory
import com.onepercent.domain.model.ChallengeStatus
import com.onepercent.domain.model.Difficulty
import com.onepercent.domain.model.UserChallenge
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ChallengeHome(
    val today: TodayChallenge,
    val picks: List<Challenge>,
    val custom: List<Challenge>,
    val doneToday: Set<String>,
    val completedTotal: Int,
    val isPremium: Boolean,
)

@HiltViewModel
class ChallengeTodayViewModel @Inject constructor(
    private val repo: ChallengeRepository,
    settings: SettingsStore,
    private val time: TimeProvider,
) : ViewModel() {
    val state: StateFlow<UiState<ChallengeHome>> = combine(repo.today, repo.history, repo.custom, settings.settings) { t, hist, custom, s ->
        val today = time.today()
        ChallengeHome(
            today = t,
            picks = ChallengeSelector.picks(com.onepercent.domain.content.ChallengeCatalog.all, today).filter { it.id != t.challenge?.id },
            custom = custom,
            doneToday = hist.filter { it.date == today && it.status == ChallengeStatus.COMPLETED }.map { it.challengeId }.toSet(),
            completedTotal = hist.count { it.status == ChallengeStatus.COMPLETED },
            isPremium = s.isPremium(time.now()),
        )
    }.asUiState().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState.Loading)

    fun complete(id: String) = viewModelScope.launch { repo.complete(id) }
    fun skip(id: String) = viewModelScope.launch { repo.skip(id) }
    fun createCustom(title: String, desc: String, cat: ChallengeCategory, minutes: Int, diff: Difficulty, steps: List<String>) =
        viewModelScope.launch { repo.createCustom(title, desc, cat, minutes, diff, steps) }
}

data class ChallengeDetail(val challenge: Challenge?, val status: ChallengeStatus?)

@HiltViewModel
class ChallengeDetailViewModel @Inject constructor(handle: SavedStateHandle, private val repo: ChallengeRepository) : ViewModel() {
    private val id = handle.toRoute<ChallengeDetailRoute>().challengeId
    val state: StateFlow<UiState<ChallengeDetail>> = combine(flow { emit(repo.find(id)) }, repo.status(id)) { c, s -> ChallengeDetail(c, s) }
        .asUiState().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState.Loading)

    fun complete() = viewModelScope.launch { repo.complete(id) }
    fun skip() = viewModelScope.launch { repo.skip(id) }
}

data class HistoryItem(val entry: UserChallenge, val challenge: Challenge?)

@HiltViewModel
class ChallengeHistoryViewModel @Inject constructor(private val repo: ChallengeRepository) : ViewModel() {
    val state: StateFlow<UiState<List<HistoryItem>>> = combine(repo.history, repo.catalog) { hist, cat ->
        val byId = cat.associateBy { it.id }
        hist.map { HistoryItem(it, byId[it.challengeId]) }
    }.asUiState().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState.Loading)
}
