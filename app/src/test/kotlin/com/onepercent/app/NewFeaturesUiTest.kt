package com.onepercent.app

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.onepercent.app.ui.screens.avatar.AvatarFigure
import com.onepercent.app.ui.screens.avatar.AvatarWithPet
import com.onepercent.app.ui.screens.avatar.PetFigure
import com.onepercent.app.ui.screens.journal.VoiceNoteRow
import com.onepercent.app.ui.screens.timer.RunningTimerCard
import com.onepercent.designsystem.theme.OnePercentTheme
import com.onepercent.domain.logic.AvatarRules
import com.onepercent.domain.logic.Gear
import com.onepercent.domain.logic.Level
import com.onepercent.domain.logic.PetColor
import com.onepercent.domain.logic.PetMood
import com.onepercent.domain.logic.PetStage
import com.onepercent.domain.logic.SkinTone
import com.onepercent.domain.logic.TimerSession
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [35], qualifiers = "w800dp-h1200dp-xxhdpi")
class NewFeaturesUiTest {
    @get:Rule val compose = createComposeRule()

    /** Writes a PNG to app/build/ui-shots so the art can be eyeballed after a test run. */
    private fun shot(tag: String, name: String) {
        val bmp = compose.onNodeWithTag(tag).captureToImage().asAndroidBitmap()
        val dir = File("build/ui-shots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        assertTrue(bmp.width > 0)
    }

    @Test fun everyLevelGearAndPetStageDraws() {
        compose.setContent {
            OnePercentTheme {
                Column(Modifier.testTag("gallery").background(Color.White)) {
                    Row {
                        Level.entries.forEachIndexed { i, l ->
                            AvatarFigure(AvatarRules.look(l.minXp, 0, 0, false, SkinTone.entries[i % SkinTone.entries.size]), size = 120.dp)
                        }
                    }
                    Row {
                        PetStage.entries.forEachIndexed { i, s -> PetFigure(s, PetColor.entries[i % PetColor.entries.size], PetMood.entries[i % 3], size = 120.dp) }
                    }
                    Row {
                        // Alternate face/hand gear that the auto loadout doesn't show at Master.
                        AvatarFigure(AvatarRules.look(5000, 0, 0, false, chosenGear = listOf(Gear.READING_GLASSES, Gear.LAUREL, Gear.LANTERN, Gear.SCARF, Gear.BACKPACK)), size = 160.dp)
                        AvatarFigure(AvatarRules.look(1000, 0, 0, false, chosenGear = listOf(Gear.SWEATBAND, Gear.WATER_BOTTLE)), size = 160.dp)
                        AvatarWithPet(AvatarRules.look(1600, 25, 3, true, petColor = PetColor.BERRY, petName = "Pip"), size = 200.dp)
                    }
                }
            }
        }
        compose.onNodeWithContentDescription("Pip the flyer", substring = true).assertExists()
        compose.onNodeWithContentDescription("Your avatar at Master level", substring = true).assertExists()
        shot("gallery", "avatar-gallery")
    }

    @Test fun runningTimerCardShowsTimeLeft() {
        val start = 1_000_000L
        val s = TimerSession.start("h1", LocalDate.of(2026, 12, 15), 20, start)
        compose.setContent { OnePercentTheme { RunningTimerCard(s, "Read", Color.Blue, { start + 5 * 60_000 }, {}) } }
        compose.onNodeWithText("15:00").assertExists()
        compose.onNodeWithText("Timer running").assertExists()
    }

    @Test fun voiceNotePlayButtonToggles() {
        compose.setContent {
            var taps by remember { mutableIntStateOf(0) }
            OnePercentTheme { VoiceNoteRow("Voice note 1", 42_000, playing = taps % 2 == 1, onPlay = { taps++ }, onRemove = null) }
        }
        compose.onNodeWithText("0:42").assertExists()
        compose.onNodeWithContentDescription("Play Voice note 1").performClick()
        compose.onNodeWithContentDescription("Stop Voice note 1").assertExists()
    }
}
