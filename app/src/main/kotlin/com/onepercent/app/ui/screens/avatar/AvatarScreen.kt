package com.onepercent.app.ui.screens.avatar

import com.baniantree.lang.tr
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import com.baniantree.lang.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import com.baniantree.lang.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.onepercent.app.data.prefs.AvatarPrefs
import com.onepercent.app.data.prefs.SettingsStore
import com.onepercent.app.data.repo.GrowthRepository
import com.onepercent.app.ui.common.StateContent
import com.onepercent.app.ui.common.UiState
import com.onepercent.app.ui.common.asUiState
import com.onepercent.designsystem.component.BodyText
import com.onepercent.designsystem.component.OpCard
import com.onepercent.designsystem.component.OpTextField
import com.onepercent.designsystem.component.OpTopBar
import com.onepercent.designsystem.component.ProgressBar
import com.onepercent.designsystem.component.SectionHeader
import com.onepercent.designsystem.theme.OnePercentTheme
import com.onepercent.designsystem.theme.Spacing
import com.onepercent.domain.logic.AvatarLook
import com.onepercent.domain.logic.AvatarRules
import com.onepercent.domain.logic.Gear
import com.onepercent.domain.logic.GearSlot
import com.onepercent.domain.logic.PetColor
import com.onepercent.domain.logic.PetMood
import com.onepercent.domain.logic.SkinTone
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AvatarData(
    val look: AvatarLook,
    val prefs: AvatarPrefs,
    val xp: Int,
    val levelProgress: Float,
    val bestStreak: Int,
    val currentStreak: Int,
)

/** Builds the avatar from real XP and streaks plus the user's choices. Shared with the profile card. */
fun avatarData(growth: GrowthRepository, settings: SettingsStore): Flow<AvatarData> = combine(growth.snapshot, settings.avatar) { s, a ->
    val best = maxOf(s.streak.longest, s.streak.current)
    AvatarData(
        look = AvatarRules.look(s.totalXp, best, s.streak.current, s.todayProgress.completed > 0, a.skin, a.gear, a.petColor, a.petName),
        prefs = a, xp = s.totalXp, levelProgress = s.levelProgress, bestStreak = best, currentStreak = s.streak.current,
    )
}

@HiltViewModel
class AvatarViewModel @Inject constructor(growth: GrowthRepository, private val settings: SettingsStore) : ViewModel() {
    val state: StateFlow<UiState<AvatarData>> = avatarData(growth, settings).asUiState().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState.Loading)

    fun toggle(d: AvatarData, gear: Gear) = viewModelScope.launch {
        settings.setGear(AvatarRules.toggle(d.look.gear, gear, d.xp).values.toSet())
    }
    fun setAuto(on: Boolean, d: AvatarData) = viewModelScope.launch { settings.setGear(if (on) null else d.look.gear.values.toSet()) }
    fun setSkin(s: SkinTone) = viewModelScope.launch { settings.setSkin(s) }
    fun setPetColor(c: PetColor) = viewModelScope.launch { settings.setPetColor(c) }
    fun setPetName(n: String) = viewModelScope.launch { settings.setPetName(n) }
}

@Composable
fun AvatarScreen(onBack: () -> Unit, vm: AvatarViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    var renaming by remember { mutableStateOf(false) }
    Scaffold(topBar = { OpTopBar("Avatar & companion", onBack) }, containerColor = MaterialTheme.colorScheme.background) { pad ->
        StateContent(state, modifier = Modifier.padding(pad)) { d ->
            val look = d.look
            Column(
                Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.gutter, vertical = Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                OpCard(Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                            AvatarFigure(look, size = 190.dp)
                            PetFigure(look.petStage, look.petColor, look.petMood, size = 110.dp, name = look.petName)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(look.level.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            Text("${d.xp} XP", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        ProgressBar(d.levelProgress, color = outfitColor(look.level))
                        val next = AvatarRules.nextUnlock(d.xp)
                        Text(
                            next?.let { "Next gear: ${it.label} at ${it.unlockXp} XP (${it.unlockXp - d.xp} to go)" } ?: "Every piece of gear unlocked. Legendary.",
                            style = MaterialTheme.typography.bodySmall, color = OnePercentTheme.colors.textSecondary,
                        )
                        look.level.next?.let { Text("Your outfit changes at ${it.title} (${it.minXp} XP).", style = MaterialTheme.typography.bodySmall, color = OnePercentTheme.colors.textSecondary) }
                    }
                }

                SectionHeader("Companion")
                OpCard(Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("${look.petName} · ${look.petStage.label}", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    when (look.petMood) {
                                        PetMood.HAPPY -> "Happy: you checked in today."
                                        PetMood.CONTENT -> "Content: your streak is going."
                                        PetMood.SLEEPY -> "Sleepy: it perks up when you check in."
                                    },
                                    style = MaterialTheme.typography.bodySmall, color = OnePercentTheme.colors.textSecondary,
                                )
                            }
                            IconButton(onClick = { renaming = true }) { Icon(Icons.Rounded.Edit, "Rename companion") }
                        }
                        BodyText(look.petStage.blurb)
                        val toNext = AvatarRules.daysToNextStage(d.bestStreak)
                        if (toNext != null) {
                            ProgressBar(AvatarRules.stageProgress(d.bestStreak), color = Color(look.petColor.argb))
                            Text("$toNext more streak day${if (toNext == 1) "" else "s"} to ${look.petStage.next!!.label}. It grows with your best streak, so a missed day never shrinks it.",
                                style = MaterialTheme.typography.bodySmall, color = OnePercentTheme.colors.textSecondary)
                        }
                        Text("Colour", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            PetColor.entries.forEach { c -> Swatch(Color(c.argb), c == look.petColor, c.label) { vm.setPetColor(c) } }
                        }
                    }
                }

                SectionHeader("Look")
                OpCard(Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        Text("Skin tone", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            SkinTone.entries.forEachIndexed { i, s -> Swatch(Color(s.argb), s == d.prefs.skin, "Skin tone ${i + 1}") { vm.setSkin(s) } }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Dress automatically", style = MaterialTheme.typography.titleSmall)
                                Text("Wear the newest gear in each slot as it unlocks.", style = MaterialTheme.typography.bodySmall, color = OnePercentTheme.colors.textSecondary)
                            }
                            Switch(d.prefs.gear == null, { vm.setAuto(it, d) })
                        }
                    }
                }

                SectionHeader("Gear")
                GearSlot.entries.forEach { slot ->
                    val items = Gear.entries.filter { it.slot == slot }
                    OpCard(Modifier.fillMaxWidth(), padding = PaddingValues(vertical = Spacing.xs)) {
                        Column {
                            Text(slot.label, style = MaterialTheme.typography.labelLarge, color = OnePercentTheme.colors.textSecondary, modifier = Modifier.padding(horizontal = Spacing.md, vertical = 6.dp))
                            items.forEach { g -> GearRow(g, AvatarRules.isUnlocked(g, d.xp), look.gear[slot] == g) { vm.toggle(d, g) } }
                        }
                    }
                }
                Text("All avatar and companion art is original to 1% Better. Your choices are saved on this phone.", style = MaterialTheme.typography.labelSmall, color = OnePercentTheme.colors.textSecondary)
            }
            if (renaming) {
                var name by remember { mutableStateOf(look.petName) }
                AlertDialog(
                    onDismissRequest = { renaming = false },
                    title = { Text("Name your companion") },
                    text = { OpTextField(name, { name = it.take(AvatarRules.MAX_PET_NAME) }, "Name") },
                    confirmButton = { TextButton({ vm.setPetName(name); renaming = false }) { Text("Save") } },
                    dismissButton = { TextButton({ renaming = false }) { Text("Cancel") } },
                )
            }
        }
    }
}

@Composable
private fun GearRow(g: Gear, unlocked: Boolean, wearing: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(enabled = unlocked, onClick = onToggle).padding(horizontal = Spacing.md, vertical = 10.dp)
            .semantics(mergeDescendants = true) { role = Role.Switch; selected = wearing },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(g.label, style = MaterialTheme.typography.titleSmall, color = if (unlocked) MaterialTheme.colorScheme.onSurface else OnePercentTheme.colors.textSecondary)
            Text(if (unlocked) g.blurb else "Unlocks at ${g.unlockXp} XP", style = MaterialTheme.typography.bodySmall, color = OnePercentTheme.colors.textSecondary)
        }
        when {
            !unlocked -> Icon(Icons.Rounded.Lock, "Locked", tint = OnePercentTheme.colors.textSecondary)
            wearing -> Text("Wearing", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            else -> Text("Wear", style = MaterialTheme.typography.labelLarge, color = OnePercentTheme.colors.textSecondary)
        }
    }
}

@Composable
private fun Swatch(color: Color, selected: Boolean, label: String, onClick: () -> Unit) {
    Box(
        Modifier.size(40.dp).clip(CircleShape).background(color)
            .border(if (selected) 3.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, CircleShape)
            .clickable(onClick = onClick).semantics { contentDescription = tr(label); this.selected = selected; role = Role.RadioButton },
        contentAlignment = Alignment.Center,
    ) { if (selected) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(18.dp)) }
}

/** Compact card for the profile tab. */
@Composable
fun AvatarProfileCard(d: AvatarData, onOpen: () -> Unit) {
    OpCard(Modifier.fillMaxWidth(), onClick = onOpen) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            AvatarWithPet(d.look, size = 104.dp)
            Column(Modifier.weight(1f)) {
                Text("Avatar & companion", style = MaterialTheme.typography.titleSmall)
                Text("${d.look.level.title} · ${d.look.gear.size} gear worn", style = MaterialTheme.typography.bodySmall, color = OnePercentTheme.colors.textSecondary)
                Text("${d.look.petName} the ${d.look.petStage.label.lowercase()}", style = MaterialTheme.typography.bodySmall, color = OnePercentTheme.colors.textSecondary)
                AvatarRules.nextUnlock(d.xp)?.let { Text("Next: ${it.label} at ${it.unlockXp} XP", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary) }
            }
        }
    }
}

