package com.onepercent.app.ui.screens.profile

import com.baniantree.lang.Lang
import com.baniantree.lang.LanguageDialog
import com.baniantree.lang.asTyped
import androidx.compose.material.icons.rounded.Language
import com.onepercent.app.ui.screens.avatar.AvatarProfileCard
import android.app.Activity
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import com.baniantree.lang.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import com.baniantree.lang.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onepercent.app.BuildConfig
import com.onepercent.app.data.billing.PurchaseOutcome
import com.onepercent.app.data.local.NotificationEntity
import com.onepercent.app.data.prefs.NudgeFrequency
import com.onepercent.app.ui.common.StateContent
import com.onepercent.app.ui.common.achievementIcon
import com.onepercent.app.ui.common.pretty
import com.onepercent.app.ui.common.short
import com.onepercent.app.ui.common.supportEmailIntent
import com.onepercent.app.ui.common.tierColor
import com.onepercent.designsystem.component.Avatar
import com.onepercent.designsystem.component.BodyText
import com.onepercent.designsystem.component.EmptyState
import com.onepercent.designsystem.component.LoadingState
import com.onepercent.designsystem.component.LogoMark
import com.onepercent.designsystem.component.Medal
import com.onepercent.designsystem.component.OpCard
import com.onepercent.designsystem.component.OpTextField
import com.onepercent.designsystem.component.OpTopBar
import com.onepercent.designsystem.component.OptionCard
import com.onepercent.designsystem.component.PrimaryButton
import com.onepercent.designsystem.component.ProgressBar
import com.onepercent.designsystem.component.SectionHeader
import com.onepercent.designsystem.component.SecondaryButton
import com.onepercent.designsystem.component.SelectChip
import com.onepercent.designsystem.component.StatTile
import com.onepercent.designsystem.component.Tag
import com.onepercent.designsystem.theme.Accent
import com.onepercent.designsystem.theme.OnePercentTheme
import com.onepercent.designsystem.theme.Spacing
import com.onepercent.designsystem.theme.ThemeMode
import com.onepercent.domain.logic.Achievements
import com.onepercent.domain.model.Goal
import com.onepercent.domain.model.Plan
import kotlinx.coroutines.launch
import java.io.File
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

@Composable
fun ProfilePhoto(path: String?, name: String, size: Dp) {
    val bmp = remember(path) { path?.takeIf { File(it).exists() }?.let { BitmapFactory.decodeFile(it)?.asImageBitmap() } }
    if (bmp != null) Image(bmp, "Profile photo", Modifier.size(size).clip(CircleShape), contentScale = ContentScale.Crop)
    else Avatar(name, size = size)
}

@Composable
private fun SettingRow(icon: ImageVector, title: String, subtitle: String? = null, tint: Color = MaterialTheme.colorScheme.onSurface, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = Spacing.md, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Icon(icon, null, tint = if (tint == MaterialTheme.colorScheme.onSurface) MaterialTheme.colorScheme.primary else tint)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = tint)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = OnePercentTheme.colors.textSecondary)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = OnePercentTheme.colors.textSecondary)
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String? = null, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.md, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = OnePercentTheme.colors.textSecondary)
        }
        Switch(checked, onChange, enabled = enabled)
    }
}

@Composable
private fun Group(content: @Composable () -> Unit) {
    OpCard(Modifier.fillMaxWidth(), padding = PaddingValues(vertical = 4.dp)) { Column { content() } }
}

// ======================= Profile =======================

@Composable
fun ProfileScreen(
    onEdit: () -> Unit,
    onSettings: () -> Unit,
    onAchievements: () -> Unit,
    onPlans: () -> Unit,
    onFriends: () -> Unit,
    onHelp: () -> Unit,
    contentPadding: PaddingValues,
    onShields: () -> Unit = {},
    onAvatar: () -> Unit = {},
    vm: ProfileViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val avatar by vm.avatar.collectAsStateWithLifecycle()
    Scaffold(topBar = { OpTopBar("Profile") { IconButton(onClick = onSettings) { Icon(Icons.Rounded.Settings, "Settings") } } }, containerColor = MaterialTheme.colorScheme.background) { pad ->
        StateContent(state, modifier = Modifier.padding(pad)) { d ->
            val s = d.snapshot
            val u = d.user
            Column(
                Modifier.fillMaxSize().padding(top = pad.calculateTopPadding()).verticalScroll(rememberScrollState())
                    .padding(start = Spacing.gutter, end = Spacing.gutter, bottom = contentPadding.calculateBottomPadding() + Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    ProfilePhoto(u?.photoPath, u?.name.orEmpty(), 76.dp)
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(asTyped(u?.name.orEmpty()), style = MaterialTheme.typography.headlineSmall)
                            if (d.isPremium) Icon(Icons.Rounded.WorkspacePremium, "Premium", tint = OnePercentTheme.colors.warning, modifier = Modifier.padding(start = 6.dp))
                        }
                        if (!u?.email.isNullOrBlank()) BodyText(u!!.email)
                        u?.let { Text("Joined ${Instant.ofEpochMilli(it.createdAt).atZone(ZoneId.systemDefault()).toLocalDate().short()}", style = MaterialTheme.typography.bodySmall, color = OnePercentTheme.colors.textSecondary) }
                    }
                    IconButton(onClick = onEdit) { Icon(Icons.Rounded.Edit, "Edit profile") }
                }
                OpCard(Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row { Text(s.level.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f)); Text("${s.totalXp} XP", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium) }
                        ProgressBar(s.levelProgress)
                    }
                }
                avatar?.let { AvatarProfileCard(it, onAvatar) }
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    StatTile("Current streak", "${s.streak.current}", Modifier.weight(1f))
                    StatTile("Longest", "${s.streak.longest}", Modifier.weight(1f))
                    StatTile("Habits done", "${s.completions.size}", Modifier.weight(1f))
                }
                SectionHeader("Achievements", action = "See all", onAction = onAchievements)
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    val shown = Achievements.all.sortedByDescending { s.unlocked[it.id] ?: 0L }.take(4)
                    shown.forEach { a -> Medal(achievementIcon(a.icon), tierColor(a.tier), a.id in s.unlocked, size = 60.dp, modifier = Modifier.clickable(onClick = onAchievements)) }
                }
                if (!d.isPremium) OpCard(Modifier.fillMaxWidth(), onClick = onPlans, color = MaterialTheme.colorScheme.primaryContainer) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        Icon(Icons.Rounded.WorkspacePremium, null, tint = OnePercentTheme.colors.warning)
                        Column(Modifier.weight(1f)) { Text("Go Premium", style = MaterialTheme.typography.titleSmall); BodyText("Advanced analytics, insights and themes.") }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null)
                    }
                }
                Group {
                    SettingRow(Icons.Rounded.Shield, "Streak shields", "Festivals, exams, travel and sick days", onClick = onShields)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingRow(Icons.Rounded.Groups, "Friends & groups", "Accountability, leaderboards, invites", onClick = onFriends)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingRow(Icons.Rounded.WorkspacePremium, "Subscription", if (d.isPremium) "Premium" else "Free plan", onClick = onPlans)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingRow(Icons.Rounded.HelpOutline, "Help & support", onClick = onHelp)
                }
            }
        }
    }
}

// ======================= Edit profile =======================

@Composable
fun EditProfileScreen(onBack: () -> Unit, vm: ProfileViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val msg by vm.message.collectAsStateWithLifecycle()
    Scaffold(topBar = { OpTopBar("Edit profile", onBack) }, containerColor = MaterialTheme.colorScheme.background) { pad ->
        StateContent(state, modifier = Modifier.padding(pad)) { d ->
            var name by remember { mutableStateOf(d.user?.name.orEmpty()) }
            var photo by remember { mutableStateOf<Uri?>(null) }
            val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { photo = it }
            Column(Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(Spacing.gutter), verticalArrangement = Arrangement.spacedBy(Spacing.md), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(contentAlignment = Alignment.BottomEnd, modifier = Modifier.clickable { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                    if (photo != null) {
                        val ctx = LocalContext.current
                        val bmp = remember(photo) { ctx.contentResolver.openInputStream(photo!!)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = 4 }) }?.asImageBitmap() }
                        if (bmp != null) Image(bmp, "New photo", Modifier.size(104.dp).clip(CircleShape), contentScale = ContentScale.Crop)
                    } else ProfilePhoto(d.user?.photoPath, name, 104.dp)
                    Box(Modifier.size(32.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.PhotoCamera, "Change photo", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
                    }
                }
                OpTextField(name, { name = it }, "Name")
                if (!d.user?.email.isNullOrBlank()) OpTextField(d.user!!.email, {}, "Email", modifier = Modifier, trailing = { Icon(Icons.Rounded.Lock, null) })
                if (msg != null) Text(msg!!, color = MaterialTheme.colorScheme.error)
                PrimaryButton("Save", { vm.saveProfile(name, photo, onBack) }, Modifier.fillMaxWidth(), loading = busy)
            }
        }
    }
}

// ======================= Settings =======================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onNotifications: () -> Unit,
    onPrivacy: () -> Unit,
    onPlans: () -> Unit,
    onHelp: () -> Unit,
    onEditProfile: () -> Unit,
    onSignedOut: () -> Unit,
    vm: ProfileViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val msg by vm.message.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var confirmDelete by remember { mutableStateOf(false) }
    var confirmSignOut by remember { mutableStateOf(false) }
    var pickLanguage by remember { mutableStateOf(false) }
    if (pickLanguage) LanguageDialog { pickLanguage = false }
    var showAbout by remember { mutableStateOf(false) }
    Scaffold(topBar = { OpTopBar("Settings", onBack) }, containerColor = MaterialTheme.colorScheme.background) { pad ->
        StateContent(state, modifier = Modifier.padding(pad)) { d ->
            val s = d.settings
            Column(Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(Spacing.gutter), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                SectionHeader("Appearance")
                Group {
                    Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        Text("Theme", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                            listOf(ThemeMode.SYSTEM to "System", ThemeMode.LIGHT to "Light", ThemeMode.DARK to "Dark").forEach { (m, l) -> SelectChip(l, s.themeMode == m, { vm.setTheme(m) }) }
                        }
                        Text("Accent", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            Accent.entries.forEach { a ->
                                val locked = a.premium && !d.isPremium
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { if (locked) onPlans() else vm.setAccent(a) }) {
                                    Box(Modifier.size(40.dp).clip(CircleShape).background(a.light), contentAlignment = Alignment.Center) {
                                        when { s.accent == a -> Icon(Icons.Rounded.Check, "Selected", tint = Color.White); locked -> Icon(Icons.Rounded.Lock, "Premium", tint = Color.White, modifier = Modifier.size(16.dp)) }
                                    }
                                    Text(a.label, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
                SectionHeader("Goals & commitment")
                Group {
                    Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        Text("Daily improvements: ${s.commitment}", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) { (1..6).forEach { n -> SelectChip("$n", s.commitment == n, { vm.setCommitment(n) }) } }
                        Text("Goals", style = MaterialTheme.typography.titleSmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Goal.entries.forEach { g -> SelectChip(g.label, g in s.goals, { vm.setGoals(if (g in s.goals) s.goals - g else s.goals + g) }) }
                        }
                    }
                }
                SectionHeader("Preferences")
                Group {
                    SettingRow(Icons.Rounded.Edit, "Edit profile", onClick = onEditProfile)
                    SettingRow(Icons.Rounded.Notifications, "Notifications", if (s.notifications.enabled) s.notifications.frequency.label else "Off", onClick = onNotifications)
                    SettingRow(Icons.Rounded.Language, "Language", Lang.currentName, onClick = { pickLanguage = true })
                    SettingRow(Icons.Rounded.Shield, "Privacy", if (s.privacy.profileVisible) "Sharing with friends" else "Private", onClick = onPrivacy)
                    SettingRow(Icons.Rounded.WorkspacePremium, "Subscription", if (d.isPremium) "Premium" else "Free plan", onClick = onPlans)
                    SettingRow(Icons.Rounded.HelpOutline, "Help & support", onClick = onHelp)
                    SettingRow(Icons.Rounded.Info, "About 1% Better", "Version ${BuildConfig.VERSION_NAME}", onClick = { showAbout = true })
                }
                SectionHeader("Your data")
                Group {
                    SettingRow(Icons.Rounded.Download, "Export personal data", "Everything as a JSON file", onClick = { scope.launch { context.startActivity(vm.exportIntent()) } })
                    if (d.user?.isLocalOnly == false) SettingRow(Icons.AutoMirrored.Rounded.Logout, "Sign out", onClick = { confirmSignOut = true })
                    SettingRow(Icons.Rounded.DeleteForever, if (d.user?.isLocalOnly == false) "Delete account" else "Delete all data", tint = MaterialTheme.colorScheme.error, onClick = { confirmDelete = true })
                }
                if (BuildConfig.DEBUG) {
                    SectionHeader("Developer (debug builds only)")
                    Group { ToggleRow("Simulate Premium", "For testing premium features without a purchase", s.debugPremium) { vm.setDebugPremium(it) } }
                }
                if (msg != null) Text(msg!!, color = MaterialTheme.colorScheme.error)
            }
        }
    }
    if (confirmSignOut) AlertDialog(
        onDismissRequest = { confirmSignOut = false },
        title = { Text("Sign out?") },
        text = { Text("Your data stays safe in your account. Unsynced changes made offline will be lost, so connect to the internet first.") },
        confirmButton = { TextButton({ confirmSignOut = false; com.baniantree.signin.GoogleSignIn.signedOut(context); vm.signOut(onSignedOut) }) { Text("Sign out") } },
        dismissButton = { TextButton({ confirmSignOut = false }) { Text("Cancel") } },
    )
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Delete everything?") },
        text = { Text("This permanently deletes your habits, history, journal and achievements${if (vm.cloud) " from this device and the cloud" else ""}. It can't be undone. Consider exporting your data first.") },
        confirmButton = { TextButton({ confirmDelete = false; com.baniantree.signin.GoogleSignIn.signedOut(context); vm.deleteAccount(onSignedOut) }, enabled = !busy) { Text("Delete permanently", color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton({ confirmDelete = false }) { Text("Cancel") } },
    )
    if (showAbout) AlertDialog(
        onDismissRequest = { showAbout = false },
        icon = { LogoMark(size = 48.dp) },
        title = { Text("1% Better") },
        text = { Text("Version ${BuildConfig.VERSION_NAME}\n\nBecome 1% better every day. Small, consistent steps — and no guilt on the days you miss.\n\nInter typeface © The Inter Project Authors, SIL Open Font License.", textAlign = TextAlign.Center) },
        confirmButton = { TextButton({ showAbout = false }) { Text("Close") } },
    )
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun NotificationSettingsScreen(onBack: () -> Unit, vm: ProfileViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<String?>(null) }
    Scaffold(topBar = { OpTopBar("Notifications", onBack) }, containerColor = MaterialTheme.colorScheme.background) { pad ->
        StateContent(state, modifier = Modifier.padding(pad)) { d ->
            val n = d.settings.notifications
            Column(Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(Spacing.gutter), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                Group { ToggleRow("Allow notifications", "Turn off to silence everything", n.enabled) { on -> vm.updateNotifications { it.copy(enabled = on) } } }
                SectionHeader("How often")
                NudgeFrequency.entries.forEach { f -> OptionCard(f.label, n.frequency == f, { vm.updateNotifications { it.copy(frequency = f) } }, subtitle = f.description) }
                SectionHeader("Categories")
                Group {
                    ToggleRow("Habit reminders", "At the time set on each habit", n.habitReminders, n.enabled) { on -> vm.updateNotifications { it.copy(habitReminders = on) } }
                    ToggleRow("Morning nudge", n.morningTime.pretty(), n.morning, n.enabled && n.frequency != NudgeFrequency.MINIMAL) { on -> vm.updateNotifications { it.copy(morning = on) } }
                    ToggleRow("Afternoon nudge", n.afternoonTime.pretty(), n.afternoon, n.enabled && n.frequency == NudgeFrequency.MORE) { on -> vm.updateNotifications { it.copy(afternoon = on) } }
                    ToggleRow("Evening reflection", n.eveningTime.pretty(), n.evening, n.enabled && n.frequency != NudgeFrequency.MINIMAL) { on -> vm.updateNotifications { it.copy(evening = on) } }
                    ToggleRow("Streak alerts", "Only when a streak of 3+ days needs you", n.streaks, n.enabled) { on -> vm.updateNotifications { it.copy(streaks = on) } }
                    ToggleRow("Friends & groups", null, n.social, n.enabled) { on -> vm.updateNotifications { it.copy(social = on) } }
                }
                SectionHeader("Times")
                Group {
                    SettingRow(Icons.Rounded.NotificationsNone, "Morning", n.morningTime.pretty()) { editing = "morning" }
                    SettingRow(Icons.Rounded.NotificationsNone, "Afternoon", n.afternoonTime.pretty()) { editing = "afternoon" }
                    SettingRow(Icons.Rounded.NotificationsNone, "Evening", n.eveningTime.pretty()) { editing = "evening" }
                    SettingRow(Icons.Rounded.NotificationsNone, "Quiet hours start", n.quietStart.pretty()) { editing = "quietStart" }
                    SettingRow(Icons.Rounded.NotificationsNone, "Quiet hours end", n.quietEnd.pretty()) { editing = "quietEnd" }
                }
                BodyText("We send at most 6 notifications a day and never during quiet hours. Reminders follow your phone's current time zone.")
            }
            editing?.let { key ->
                val current = when (key) { "morning" -> n.morningTime; "afternoon" -> n.afternoonTime; "evening" -> n.eveningTime; "quietStart" -> n.quietStart; else -> n.quietEnd }
                val tp = rememberTimePickerState(current.hour, current.minute)
                AlertDialog(
                    onDismissRequest = { editing = null },
                    text = { TimePicker(tp) },
                    confirmButton = {
                        TextButton({
                            val t = LocalTime.of(tp.hour, tp.minute)
                            vm.updateNotifications {
                                when (key) { "morning" -> it.copy(morningTime = t); "afternoon" -> it.copy(afternoonTime = t); "evening" -> it.copy(eveningTime = t); "quietStart" -> it.copy(quietStart = t); else -> it.copy(quietEnd = t) }
                            }
                            editing = null
                        }) { Text("Set") }
                    },
                    dismissButton = { TextButton({ editing = null }) { Text("Cancel") } },
                )
            }
        }
    }
}

@Composable
fun PrivacyScreen(onBack: () -> Unit, vm: ProfileViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    Scaffold(topBar = { OpTopBar("Privacy", onBack) }, containerColor = MaterialTheme.colorScheme.background) { pad ->
        StateContent(state, modifier = Modifier.padding(pad)) { d ->
            val p = d.settings.privacy
            Column(Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(Spacing.gutter), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                OpCard(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.primaryContainer) {
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        Icon(Icons.Rounded.Lock, null, tint = MaterialTheme.colorScheme.primary)
                        BodyText("Your profile is private by default. Your journal is never shared with anyone, under any setting.")
                    }
                }
                Group {
                    ToggleRow("Visible to friends", "Friends can see your name and level", p.profileVisible) { on -> vm.updatePrivacy { it.copy(profileVisible = on) } }
                    ToggleRow("Share streak", null, p.shareStreak, p.profileVisible) { on -> vm.updatePrivacy { it.copy(shareStreak = on) } }
                    ToggleRow("Share XP (leaderboards)", null, p.shareXp, p.profileVisible) { on -> vm.updatePrivacy { it.copy(shareXp = on) } }
                    ToggleRow("Share achievements", null, p.shareAchievements, p.profileVisible) { on -> vm.updatePrivacy { it.copy(shareAchievements = on) } }
                }
                if (!vm.cloud) BodyText("Sharing applies when you use a cloud account. Right now everything stays on this device.")
                if (BuildConfig.PRIVACY_POLICY_URL.isNotBlank()) {
                    val ctx = LocalContext.current
                    SecondaryButton("Read the privacy policy", { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(BuildConfig.PRIVACY_POLICY_URL))) }, Modifier.fillMaxWidth())
                }
            }
        }
    }
}

// ======================= Plans & payment =======================

@Composable
fun PlansScreen(onBack: () -> Unit, onPurchased: (Plan) -> Unit, vm: PlansViewModel = hiltViewModel()) {
    val st by vm.billingState.collectAsStateWithLifecycle()
    val premium by vm.isPremium.collectAsStateWithLifecycle()
    val restoreMsg by vm.restoreMessage.collectAsStateWithLifecycle()
    val activity = LocalContext.current as? Activity
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        vm.outcomes.collect { o ->
            when (o) {
                is PurchaseOutcome.Success -> onPurchased(o.plan)
                PurchaseOutcome.Pending -> error = "Your payment is pending. Premium unlocks as soon as Google Play confirms it."
                PurchaseOutcome.Cancelled -> error = null
                is PurchaseOutcome.Failed -> error = o.message
            }
        }
    }
    Scaffold(topBar = { OpTopBar("Premium", onBack) }, containerColor = MaterialTheme.colorScheme.background) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(Spacing.gutter), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.WorkspacePremium, null, tint = OnePercentTheme.colors.warning, modifier = Modifier.size(64.dp)) }
            Text("Grow faster with Premium", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            if (premium) OpCard(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.primaryContainer) {
                Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.CheckCircle, null, tint = OnePercentTheme.colors.success); Text("  You're on Premium. Thank you!", style = MaterialTheme.typography.titleSmall) }
            }
            OpCard(Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    listOf(
                        "Advanced analytics — monthly, yearly and per-habit trends",
                        "Weekly growth insights and reports",
                        "Unlimited custom challenges",
                        "Mood & habit journal insights",
                        "Exclusive habit templates",
                        "Premium themes",
                    ).forEach { Row { Icon(Icons.Rounded.Star, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp)); Text("  $it", style = MaterialTheme.typography.bodyMedium) } }
                }
            }
            BodyText("Everything you need to build habits stays free forever: unlimited habits, daily progress, challenges, journal and achievements.")
            when {
                st.loading -> LoadingState()
                st.error != null && st.offers.isEmpty() -> {
                    Text(st.error!!, color = OnePercentTheme.colors.textSecondary, style = MaterialTheme.typography.bodyMedium)
                    SecondaryButton("Try again", vm::retry, Modifier.fillMaxWidth())
                }
                else -> st.offers.forEach { o ->
                    OpCard(Modifier.fillMaxWidth(), onClick = { activity?.let { vm.buy(it, o) } }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(if (o.plan == Plan.ANNUAL) "Annual" else "Monthly", style = MaterialTheme.typography.titleMedium)
                                Text("${o.price} / ${if (o.plan == Plan.ANNUAL) "year" else "month"}", style = MaterialTheme.typography.bodyMedium, color = OnePercentTheme.colors.textSecondary)
                            }
                            if (o.plan == Plan.ANNUAL) Tag("Best value", OnePercentTheme.colors.success)
                        }
                    }
                }
            }
            if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            SecondaryButton("Restore purchases", vm::restore, Modifier.fillMaxWidth(), icon = Icons.Rounded.Restore)
            if (restoreMsg != null) BodyText(restoreMsg!!)
            Text(
                "Subscriptions renew automatically until cancelled. Manage or cancel any time in Google Play → Payments & subscriptions.",
                style = MaterialTheme.typography.bodySmall, color = OnePercentTheme.colors.textSecondary,
            )
        }
    }
}

@Composable
fun PaymentConfirmScreen(plan: String, onDone: () -> Unit) {
    Scaffold(containerColor = MaterialTheme.colorScheme.background) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(Spacing.gutter), verticalArrangement = Arrangement.spacedBy(Spacing.md, Alignment.CenterVertically), horizontalAlignment = Alignment.CenterHorizontally) {
            Medal(Icons.Rounded.WorkspacePremium, OnePercentTheme.colors.warning, unlocked = true, size = 112.dp)
            Text("Welcome to Premium", style = MaterialTheme.typography.headlineMedium)
            BodyText("Your ${if (plan == Plan.ANNUAL.name) "annual" else "monthly"} subscription is active. Advanced analytics, insights and themes are unlocked.", center = true)
            PrimaryButton("Start exploring", onDone, Modifier.fillMaxWidth())
        }
    }
}

// ======================= Help =======================

@Composable
fun HelpScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val faqs = listOf(
        "What counts as a streak day?" to "A day counts when you reach your daily commitment (habits plus the 1% challenge). Days with nothing scheduled are rest days and never break a streak.",
        "I missed a day. Did I lose everything?" to "Never. Your history, XP, longest streak and achievements stay. Your current streak restarts — and one habit today begins a new one.",
        "Can I fix a check-in I forgot?" to "Yes. Open a habit, then History, and tick any day from the last 7 days.",
        "How are percentages calculated?" to "Only from your real check-ins: completed ÷ scheduled. Flexible habits (e.g. 3× a week) count toward their weekly target.",
        "Does the app work offline?" to "Completely. Everything saves on your phone first and syncs to your account when you're back online.",
        "Who can see my journal?" to "Only you. Journal entries are never shared, even with friends.",
        "How do I cancel Premium?" to "In Google Play → Payments & subscriptions → Subscriptions. You keep Premium until the end of the paid period.",
        "Why are reminders a few minutes late?" to "Android batches background work to save battery. Reminders still follow your local time, even when you travel.",
    )
    Scaffold(topBar = { OpTopBar("Help & support", onBack) }, containerColor = MaterialTheme.colorScheme.background) { pad ->
        LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(Spacing.gutter), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            items(faqs) { (q, a) ->
                var open by remember { mutableStateOf(false) }
                OpCard(Modifier.fillMaxWidth(), onClick = { open = !open }) {
                    Column { Text(q, style = MaterialTheme.typography.titleSmall); if (open) BodyText(a, Modifier.padding(top = 6.dp)) }
                }
            }
            item {
                val email = supportEmailIntent("1% Better support (v${BuildConfig.VERSION_NAME})")
                if (email != null) PrimaryButton("Contact support", { context.startActivity(email) }, Modifier.fillMaxWidth().padding(top = Spacing.sm))
                else BodyText("Support email will appear here once it's configured for this build.", Modifier.padding(top = Spacing.sm))
            }
        }
    }
}

// ======================= Notification center =======================

@Composable
fun NotificationCenterScreen(onBack: () -> Unit, onTarget: (String) -> Unit, vm: NotificationCenterViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.markAllRead() }
    Scaffold(topBar = { OpTopBar("Notifications", onBack) { TextButton(vm::clear) { Text("Clear") } } }, containerColor = MaterialTheme.colorScheme.background) { pad ->
        StateContent(state, modifier = Modifier.padding(pad)) { list ->
            if (list.isEmpty()) { EmptyState(Icons.Rounded.NotificationsNone, "All caught up", "Reminders, streaks and achievements will show up here.", Modifier.padding(pad)); return@StateContent }
            LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(Spacing.gutter), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                items(list, key = { it.id }) { n -> NotificationRow(n) { vm.open(n); n.target?.let(onTarget) } }
                if (list.size >= 30) item { SecondaryButton("Load more", vm::more, Modifier.fillMaxWidth()) }
            }
        }
    }
}

@Composable
private fun NotificationRow(n: NotificationEntity, onClick: () -> Unit) {
    OpCard(Modifier.fillMaxWidth(), onClick = onClick, padding = PaddingValues(Spacing.sm)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Icon(
                when (n.type) { "achievement" -> Icons.Rounded.WorkspacePremium; "streak" -> Icons.Rounded.Star; else -> Icons.Rounded.Notifications },
                null, tint = if (n.read) OnePercentTheme.colors.textSecondary else MaterialTheme.colorScheme.primary,
            )
            Column(Modifier.weight(1f)) {
                Text(n.title, style = MaterialTheme.typography.titleSmall)
                BodyText(n.message)
                Text(Instant.ofEpochMilli(n.createdAt).atZone(ZoneId.systemDefault()).toLocalDate().short(), style = MaterialTheme.typography.labelSmall, color = OnePercentTheme.colors.textSecondary)
            }
        }
    }
}
