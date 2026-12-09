package com.onepercent.app.ui.screens.journal

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.onepercent.app.data.core.TimeProvider
import com.onepercent.app.data.core.friendlyMessage
import com.onepercent.app.data.prefs.SettingsStore
import com.onepercent.app.data.repo.GrowthRepository
import com.onepercent.app.data.repo.JournalDraft
import com.onepercent.app.data.repo.JournalRepository
import com.onepercent.app.ui.common.UiState
import com.onepercent.app.ui.common.asUiState
import com.onepercent.app.ui.navigation.JournalDetailRoute
import com.onepercent.app.ui.navigation.JournalEditRoute
import com.onepercent.domain.model.JournalEntry
import com.onepercent.domain.model.Mood
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@HiltViewModel
class JournalListViewModel @Inject constructor(private val repo: JournalRepository, private val time: TimeProvider) : ViewModel() {
    val query = MutableStateFlow("")
    val month = MutableStateFlow(YearMonth.from(time.today()))
    val today: LocalDate get() = time.today()

    val entries: StateFlow<UiState<List<JournalEntry>>> = query.debounce(200).flatMapLatest { q -> if (q.isBlank()) repo.entries else repo.search(q) }
        .asUiState().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState.Loading)

    val all: StateFlow<List<JournalEntry>> = repo.entries.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun shiftMonth(by: Long) = month.update { it.plusMonths(by) }
}

data class JournalEditState(
    val date: LocalDate,
    val mood: Mood? = null,
    val accomplished: String = "",
    val learned: String = "",
    val improve: String = "",
    val gratitude: String = "",
    val notes: String = "",
    val loading: Boolean = true,
    val saving: Boolean = false,
    val error: String? = null,
    val existing: Boolean = false,
)

@HiltViewModel
class JournalEditViewModel @Inject constructor(handle: SavedStateHandle, private val repo: JournalRepository, private val time: TimeProvider) : ViewModel() {
    private val date = handle.toRoute<JournalEditRoute>().date?.let(LocalDate::parse) ?: time.today()
    private val _state = MutableStateFlow(JournalEditState(date))
    val state: StateFlow<JournalEditState> = _state

    init {
        viewModelScope.launch {
            val e = repo.forDate(date)
            _state.value = if (e == null) JournalEditState(date, loading = false)
            else JournalEditState(date, e.mood, e.accomplished, e.learned, e.improve, e.gratitude, e.notes, loading = false, existing = true)
        }
    }

    fun update(t: (JournalEditState) -> JournalEditState) = _state.update { t(it).copy(error = null) }

    fun save(onDone: () -> Unit) {
        val s = _state.value
        val draft = JournalDraft(s.mood, s.accomplished, s.learned, s.improve, s.gratitude, s.notes)
        if (draft.isEmpty) { _state.update { it.copy(error = "Pick a mood or write a few words first.") }; return }
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            runCatching { repo.save(s.date, draft) }
                .onSuccess { onDone() }
                .onFailure { e -> _state.update { it.copy(saving = false, error = e.friendlyMessage()) } }
        }
    }
}

@HiltViewModel
class JournalDetailViewModel @Inject constructor(handle: SavedStateHandle, private val repo: JournalRepository) : ViewModel() {
    private val id = handle.toRoute<JournalDetailRoute>().entryId
    val state: StateFlow<UiState<JournalEntry?>> = repo.entry(id).asUiState().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState.Loading)
    fun delete(onDone: () -> Unit) = viewModelScope.launch { repo.delete(id); onDone() }
}

data class MoodData(
    val last30: List<Pair<LocalDate, Mood?>>,
    val counts: Map<Mood, Int>,
    val average: Double?,
    /** Average habit completion on days with each mood (premium insight). */
    val completionByMood: Map<Mood, Int>,
    val isPremium: Boolean,
    val today: LocalDate,
)

@HiltViewModel
class MoodViewModel @Inject constructor(journal: JournalRepository, growth: GrowthRepository, settings: SettingsStore, private val time: TimeProvider) : ViewModel() {
    val state: StateFlow<UiState<MoodData>> = combine(journal.entries, growth.snapshot, settings.settings) { entries, s, prefs ->
        val today = time.today()
        val byDate = entries.associateBy { it.date }
        val last30 = (29 downTo 0).map { today.minusDays(it.toLong()) }.map { it to byDate[it]?.mood }
        val moods = entries.mapNotNull { it.mood }
        val completion = entries.filter { it.mood != null }.groupBy { it.mood!! }.mapValues { (_, list) ->
            val days = list.map { s.calc.day(it.date) }.filter { it.total > 0 }
            if (days.isEmpty()) -1 else days.sumOf { it.percent } / days.size
        }.filterValues { it >= 0 }
        MoodData(last30, moods.groupingBy { it }.eachCount(), moods.takeIf { it.isNotEmpty() }?.map { it.score }?.average(), completion, prefs.isPremium(time.now()), today)
    }.asUiState().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState.Loading)
}
