package com.onepercent.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import com.onepercent.app.ui.components.HabitCard
import com.onepercent.app.ui.components.HabitRow
import com.onepercent.designsystem.component.ProgressRing
import com.onepercent.designsystem.theme.OnePercentTheme
import com.onepercent.domain.logic.Streak
import com.onepercent.domain.model.Frequency
import com.onepercent.domain.model.Habit
import com.onepercent.domain.model.HabitCategory
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class, sdk = [35])
class HabitCardUiTest {
    @get:Rule val compose = createComposeRule()

    private val habit = Habit("h", "Drink water", category = HabitCategory.HEALTH, icon = "water", color = 0xFF6C63FF, frequency = Frequency.Daily, startDate = LocalDate.of(2026, 1, 1), createdAt = Instant.EPOCH)

    @Test fun oneTapCompletionTogglesState() {
        compose.setContent {
            var done by remember { mutableStateOf(false) }
            OnePercentTheme { HabitCard(HabitRow(habit, done, Streak(4, 9)), onToggle = { done = !done }, onOpen = {}) }
        }
        compose.onNodeWithText("Drink water").assertIsDisplayed()
        compose.onNodeWithText("4").assertIsDisplayed() // current streak
        val check = compose.onNodeWithContentDescription("Drink water")
        check.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Not done"))
        check.performClick()
        check.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Done"))
        check.performClick()
        check.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Not done"))
    }

    @Test fun progressRingIsAccessible() {
        compose.setContent { OnePercentTheme { ProgressRing(0.65f) } }
        compose.onNodeWithContentDescription("65 percent").assertIsDisplayed()
    }
}
