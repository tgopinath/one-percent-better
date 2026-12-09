package com.onepercent.app.ui.screens.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.onepercent.app.data.core.TimeProvider
import com.onepercent.app.data.prefs.SettingsStore
import com.onepercent.app.data.repo.AuthRepository
import com.onepercent.app.data.repo.HabitRepository
import com.onepercent.app.data.notifications.ReminderScheduler
import com.onepercent.domain.content.HabitColors
import com.onepercent.domain.content.HabitTemplate
import com.onepercent.domain.logic.RecommendationEngine
import com.onepercent.domain.model.Goal
import com.onepercent.domain.model.Habit
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.util.UUID
import javax.inject.Inject

data class OnboardingState(
    val name: String = "",
    val goals: Set<Goal> = emptySet(),
    val currentHabits: String = "",
    val minutes: Int = 0,
    val challenge: String = "",
    val reminder: LocalTime? = null,
    val commitment: Int = 3,
    val recommended: List<HabitTemplate> = emptyList(),
    val chosen: Set<String> = emptySet(),
    val saving: Boolean = false,
)

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val settings: SettingsStore,
    private val habits: HabitRepository,
    private val auth: AuthRepository,
    private val recommendations: RecommendationEngine,
    private val reminders: ReminderScheduler,
    private val time: TimeProvider,
) : ViewModel() {
    private val _state = MutableStateFlow(OnboardingState())
    val state: StateFlow<OnboardingState> = _state

    init {
        viewModelScope.launch { _state.update { it.copy(name = auth.current()?.name.orEmpty().substringBefore(" ")) } }
    }

    fun toggleGoal(g: Goal) = _state.update { it.copy(goals = if (g in it.goals) it.goals - g else it.goals + g) }
    fun setCurrent(v: String) = _state.update { it.copy(currentHabits = v) }
    fun setMinutes(v: Int) = _state.update { it.copy(minutes = v) }
    fun setChallenge(v: String) = _state.update { it.copy(challenge = v) }
    fun setReminder(v: LocalTime) = _state.update { it.copy(reminder = v) }
    fun setCommitment(v: Int) = _state.update { it.copy(commitment = v.coerceIn(1, 10)) }

    fun prepareRecommendations() = _state.update { s ->
        val recs = recommendations.starterHabits(s.goals, s.minutes.takeIf { it > 0 } ?: 15)
        s.copy(recommended = recs, chosen = recs.map { it.id }.toSet())
    }

    fun toggleTemplate(id: String) = _state.update { it.copy(chosen = if (id in it.chosen) it.chosen - id else it.chosen + id) }

    fun finish(onDone: () -> Unit) {
        val s = _state.value
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            val morning = s.reminder ?: LocalTime.of(8, 0)
            settings.saveOnboarding(s.goals, s.currentHabits, s.minutes.takeIf { it > 0 } ?: 15, s.challenge, morning)
            settings.setCommitment(s.commitment)
            s.recommended.filter { it.id in s.chosen }.forEachIndexed { i, t ->
                habits.save(
                    Habit(
                        id = UUID.randomUUID().toString(), title = t.title, description = t.description, category = t.category,
                        icon = t.icon, color = HabitColors.all[i % HabitColors.all.size], frequency = t.frequency,
                        startDate = time.today(), reminderTime = t.suggestedTime ?: morning, difficulty = t.difficulty, createdAt = time.now(),
                    ),
                )
            }
            settings.setOnboardingDone(true)
            reminders.rescheduleAll()
            onDone()
        }
    }
}
