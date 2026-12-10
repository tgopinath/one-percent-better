package com.onepercent.app.ui.screens.shields

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.onepercent.app.data.core.TimeProvider
import com.onepercent.app.data.repo.ShieldRejected
import com.onepercent.app.data.repo.ShieldRepository
import com.onepercent.app.data.repo.ShieldState
import com.onepercent.app.ui.common.UiState
import com.onepercent.app.ui.common.asUiState
import com.onepercent.domain.content.ThemedChallenges
import com.onepercent.domain.logic.ShieldPolicy
import com.onepercent.domain.model.Festival
import com.onepercent.domain.model.ShieldReason
import com.onepercent.domain.model.StreakShield
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.MonthDay
import javax.inject.Inject

/** A one-tap starting point in the "new shield" form. Dates are left to the user except for fixed-date festivals. */
data class ShieldSuggestion(val label: String, val reason: ShieldReason, val festival: Festival? = null, val days: Int) {
    val hasTheme: Boolean get() = ThemedChallenges.forShield(reason, festival).isNotEmpty()

    companion object {
        val all: List<ShieldSuggestion> = Festival.entries.map { ShieldSuggestion(it.label, ShieldReason.FESTIVAL, it, it.suggestedDays) } + listOf(
            ShieldSuggestion("Exam week", ShieldReason.EXAMS, days = 7),
            ShieldSuggestion("Travel", ShieldReason.TRAVEL, days = 3),
            ShieldSuggestion("Illness", ShieldReason.ILLNESS, days = 3),
            ShieldSuggestion("Custom", ShieldReason.OTHER, days = 2),
        )
    }
}

data class ShieldForm(
    val open: Boolean = false,
    val suggestion: ShieldSuggestion? = null,
    val name: String = "",
    val reason: ShieldReason = ShieldReason.OTHER,
    val festival: Festival? = null,
    val start: LocalDate? = null,
    val end: LocalDate? = null,
    val themed: Boolean = true,
    val problems: List<ShieldPolicy.Problem> = emptyList(),
    val saving: Boolean = false,
) {
    val days: Int get() = if (start != null && end != null && !end.isBefore(start)) (end.toEpochDay() - start.toEpochDay() + 1).toInt() else 0
    val hasTheme: Boolean get() = ThemedChallenges.forShield(reason, festival).isNotEmpty()
    val canSave: Boolean get() = name.isNotBlank() && start != null && end != null && problems.isEmpty() && !saving
}

@HiltViewModel
class ShieldViewModel @Inject constructor(
    private val repo: ShieldRepository,
    private val time: TimeProvider,
) : ViewModel() {
    val state: StateFlow<UiState<ShieldState>> = repo.state.asUiState().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState.Loading)

    private val _form = MutableStateFlow(ShieldForm())
    val form: StateFlow<ShieldForm> = _form

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message

    val today: LocalDate get() = time.today()

    fun openForm() = _form.update { ShieldForm(open = true) }
    fun closeForm() = _form.update { ShieldForm() }

    fun pick(s: ShieldSuggestion) {
        val today = time.today()
        // Only Christmas has a fixed date; every other festival moves, so the user picks the days.
        val fixed = s.festival?.fixedStart?.let { (m, d) ->
            MonthDay.of(m, d).atYear(today.year).let { if (it.plusDays(s.days.toLong() - 1).isBefore(today)) it.plusYears(1) else it }
        }
        val start = fixed ?: _form.value.start
        val end = start?.plusDays(s.days.toLong() - 1)
        edit { it.copy(suggestion = s, name = if (s.reason == ShieldReason.OTHER) it.name else s.label, reason = s.reason, festival = s.festival, start = start, end = end) }
    }

    fun setName(v: String) = edit { it.copy(name = v.take(40)) }
    fun setRange(start: LocalDate, end: LocalDate) = edit { it.copy(start = start, end = end) }
    fun setThemed(v: Boolean) = edit { it.copy(themed = v) }

    private fun edit(transform: (ShieldForm) -> ShieldForm) {
        _form.update(transform)
        validate()
    }

    private fun validate() = viewModelScope.launch {
        val f = _form.value
        val start = f.start ?: return@launch
        val end = f.end ?: return@launch
        val problems = repo.check(StreakShield("draft", f.name.ifBlank { "draft" }, f.reason, start, end, time.today(), f.festival))
        _form.update { if (it.start == start && it.end == end) it.copy(problems = problems) else it }
    }

    fun save() {
        val f = _form.value
        val start = f.start ?: return
        val end = f.end ?: return
        _form.update { it.copy(saving = true) }
        viewModelScope.launch {
            runCatching { repo.create(f.name, f.reason, start, end, f.festival, f.themed && f.hasTheme) }
                .onSuccess { s -> _form.update { ShieldForm() }; _message.value = "${s.name} shield is set: ${s.days} day${if (s.days == 1) "" else "s"}." }
                .onFailure { e -> _form.update { it.copy(saving = false, problems = (e as? ShieldRejected)?.problems ?: it.problems) } }
        }
    }

    fun endEarly(id: String) = viewModelScope.launch { repo.endEarly(id); _message.value = "Shield ended. Unused days went back to your bank." }
    fun delete(id: String) = viewModelScope.launch { if (repo.delete(id)) _message.value = "Shield removed." }
    fun setThemedChallenges(id: String, on: Boolean) = viewModelScope.launch { repo.setThemedChallenges(id, on) }
    fun messageShown() { _message.value = null }
}
