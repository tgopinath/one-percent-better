package com.onepercent.app.ui.screens.social

import com.baniantree.lang.asTyped
import com.baniantree.lang.tr
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonOff
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import com.baniantree.lang.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import com.baniantree.lang.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onepercent.app.ui.common.StateContent
import com.onepercent.app.ui.common.inviteIntent
import com.onepercent.designsystem.component.Avatar
import com.onepercent.designsystem.component.BodyText
import com.onepercent.designsystem.component.EmptyState
import com.onepercent.designsystem.component.OpCard
import com.onepercent.designsystem.component.OpTextField
import com.onepercent.designsystem.component.OpTopBar
import com.onepercent.designsystem.component.PrimaryButton
import com.onepercent.designsystem.component.SecondaryButton
import com.onepercent.designsystem.component.SectionHeader
import com.onepercent.designsystem.component.SelectChip
import com.onepercent.designsystem.component.StatTile
import com.onepercent.designsystem.component.Tag
import com.onepercent.designsystem.theme.OnePercentTheme
import com.onepercent.designsystem.theme.Spacing

@Composable
private fun NeedsCloud(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Column(modifier.padding(Spacing.gutter), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
        EmptyState(Icons.Rounded.Groups, "Friends need a cloud account", "Sign in with a cloud account to add friends, join groups and compare progress. Everything else works without one.")
        SecondaryButton("Invite friends to 1% Better", { context.startActivity(inviteIntent(context, null)) }, Modifier.fillMaxWidth(), icon = Icons.Rounded.Share)
    }
}

private fun copy(context: Context, text: String) {
    (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("code", text))
}

@Composable
fun FriendsScreen(onBack: () -> Unit, onOpen: (String) -> Unit, onGroups: () -> Unit, onLeaderboard: () -> Unit, vm: FriendsViewModel = hiltViewModel()) {
    val context = LocalContext.current
    Scaffold(
        topBar = {
            OpTopBar("Friends", onBack) {
                IconButton(onClick = onGroups) { Icon(Icons.Rounded.Groups, "Groups") }
                IconButton(onClick = onLeaderboard) { Icon(Icons.Rounded.Leaderboard, "Leaderboard") }
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { pad ->
        if (!vm.available) { NeedsCloud(Modifier.padding(pad)); return@Scaffold }
        val code by vm.myCode.collectAsStateWithLifecycle()
        val msg by vm.message.collectAsStateWithLifecycle()
        val busy by vm.busy.collectAsStateWithLifecycle()
        val input by vm.codeInput.collectAsStateWithLifecycle()
        val state by vm.friends.collectAsStateWithLifecycle()
        LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(Spacing.gutter), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            item {
                OpCard(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.primaryContainer) {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        Text("Your friend code", style = MaterialTheme.typography.labelMedium)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(code ?: "…", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                            IconButton(onClick = { code?.let { copy(context, it) } }) { Icon(Icons.Rounded.ContentCopy, "Copy code") }
                            IconButton(onClick = { context.startActivity(inviteIntent(context, code)) }) { Icon(Icons.Rounded.Share, "Share invite") }
                        }
                        BodyText("Friends only see what you choose to share in Privacy settings. Your journal is never shared.")
                    }
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    OpTextField(input, { vm.codeInput.value = it }, "Friend's code", Modifier.weight(1f))
                    PrimaryButton("Add", vm::send, loading = busy, enabled = input.isNotBlank(), icon = Icons.Rounded.PersonAdd)
                }
            }
            if (msg != null) item { Text(msg!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary) }
            item {
                StateContent(state, onRetry = null) { list ->
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        val incoming = list.filter { it.friendship.status == "pending" && it.friendship.incoming }
                        val outgoing = list.filter { it.friendship.status == "pending" && !it.friendship.incoming }
                        val friends = list.filter { it.friendship.status == "accepted" }
                        if (incoming.isNotEmpty()) {
                            SectionHeader("Requests")
                            incoming.forEach { f ->
                                OpCard(Modifier.fillMaxWidth(), padding = PaddingValues(Spacing.sm)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                        Avatar(f.profile?.name ?: "?")
                                        Text(asTyped(f.profile?.name ?: tr("Someone")), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                                        TextButton({ vm.respond(f.friendship.id, false) }) { Text("Decline") }
                                        TextButton({ vm.respond(f.friendship.id, true) }) { Text("Accept") }
                                    }
                                }
                            }
                        }
                        SectionHeader("Friends (${friends.size})")
                        if (friends.isEmpty()) EmptyState(Icons.Rounded.PersonAdd, "No friends yet", "Share your code or invite link. Friends make habits stick.")
                        friends.forEach { f ->
                            OpCard(Modifier.fillMaxWidth(), onClick = { onOpen(f.friendship.otherUid) }, padding = PaddingValues(Spacing.sm)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                    Avatar(f.profile?.name ?: "?")
                                    Column(Modifier.weight(1f)) {
                                        Text(asTyped(f.profile?.name ?: tr("Friend")), style = MaterialTheme.typography.titleSmall)
                                        Text(listOfNotNull(f.profile?.level, f.profile?.streak?.let { "$it-day streak" }).joinToString(" · ").ifBlank { "Progress private" }, style = MaterialTheme.typography.bodySmall, color = OnePercentTheme.colors.textSecondary)
                                    }
                                }
                            }
                        }
                        if (outgoing.isNotEmpty()) { SectionHeader("Sent"); outgoing.forEach { BodyText("Waiting for ${it.profile?.name ?: "a friend"} to accept") } }
                    }
                }
            }
        }
    }
}

@Composable
fun FriendProfileScreen(onBack: () -> Unit, vm: FriendProfileViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val msg by vm.message.collectAsStateWithLifecycle()
    var reporting by remember { mutableStateOf(false) }
    Scaffold(topBar = { OpTopBar("Friend", onBack) }, containerColor = MaterialTheme.colorScheme.background) { pad ->
        StateContent(state, onRetry = { vm.load() }, modifier = Modifier.padding(pad)) { p ->
            if (p == null) { EmptyState(Icons.Rounded.PersonOff, "Profile is private", "This person hasn't shared their progress.", Modifier.padding(pad)); return@StateContent }
            Column(Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(Spacing.gutter), verticalArrangement = Arrangement.spacedBy(Spacing.md), horizontalAlignment = Alignment.CenterHorizontally) {
                Avatar(p.name, size = 88.dp)
                Text(asTyped(p.name), style = MaterialTheme.typography.headlineSmall)
                p.level?.let { Tag(it) }
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    StatTile("Streak", p.streak?.toString() ?: "—", Modifier.weight(1f))
                    StatTile("This week", p.weeklyXp?.let { "$it XP" } ?: "—", Modifier.weight(1f))
                    StatTile("Total", p.totalXp?.let { "$it XP" } ?: "—", Modifier.weight(1f))
                }
                if (p.achievements.isNotEmpty()) OpCard(Modifier.fillMaxWidth()) {
                    Column { Text("Achievements", style = MaterialTheme.typography.titleSmall); BodyText(p.achievements.joinToString(" · ")) }
                }
                if (msg != null) Text(msg!!, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
                SecondaryButton("Remove friend", { vm.remove(onBack) }, Modifier.fillMaxWidth(), icon = Icons.Rounded.PersonRemove)
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    TextButton({ vm.block(onBack) }) { Icon(Icons.Rounded.Block, null); Text(" Block") }
                    TextButton({ reporting = true }) { Icon(Icons.Rounded.Flag, null); Text(" Report") }
                }
            }
        }
    }
    if (reporting) {
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { reporting = false },
            title = { Text("Report this person") },
            text = { OpTextField(reason, { reason = it }, "What's wrong?", singleLine = false, minLines = 3) },
            confirmButton = { TextButton({ vm.report(reason); reporting = false }, enabled = reason.isNotBlank()) { Text("Report") } },
            dismissButton = { TextButton({ reporting = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun GroupsScreen(onBack: () -> Unit, vm: GroupsViewModel = hiltViewModel()) {
    val context = LocalContext.current
    var name by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    Scaffold(topBar = { OpTopBar("Accountability groups", onBack) }, containerColor = MaterialTheme.colorScheme.background) { pad ->
        if (!vm.available) { NeedsCloud(Modifier.padding(pad)); return@Scaffold }
        val state by vm.groups.collectAsStateWithLifecycle()
        val msg by vm.message.collectAsStateWithLifecycle()
        LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(Spacing.gutter), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            item { BodyText("Small groups keep each other going. Members see each other's shared weekly XP and streaks — nothing private.") }
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    OpTextField(name, { name = it }, "New group name", Modifier.weight(1f))
                    PrimaryButton("Create", { vm.create(name); name = "" }, enabled = name.isNotBlank(), icon = Icons.Rounded.GroupAdd)
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    OpTextField(code, { code = it }, "Group invite code", Modifier.weight(1f))
                    SecondaryButton("Join", { vm.join(code); code = "" }, enabled = code.isNotBlank())
                }
            }
            if (msg != null) item { Text(msg!!, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall) }
            item {
                StateContent(state) { groups ->
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        if (groups.isEmpty()) EmptyState(Icons.Rounded.Groups, "No groups yet", "Create one for friends, family or teammates.")
                        groups.forEach { g ->
                            OpCard(Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(asTyped(g.name), style = MaterialTheme.typography.titleMedium)
                                    BodyText("${g.members.size} member${if (g.members.size == 1) "" else "s"} · Code ${g.inviteCode}")
                                    Row {
                                        TextButton({ copy(context, g.inviteCode) }) { Text("Copy code") }
                                        TextButton({ vm.leave(g.id) }) { Text("Leave", color = MaterialTheme.colorScheme.error) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LeaderboardScreen(onBack: () -> Unit, vm: LeaderboardViewModel = hiltViewModel()) {
    Scaffold(topBar = { OpTopBar("Weekly leaderboard", onBack) }, containerColor = MaterialTheme.colorScheme.background) { pad ->
        if (!vm.available) { NeedsCloud(Modifier.padding(pad)); return@Scaffold }
        val state by vm.state.collectAsStateWithLifecycle()
        val groups by vm.groups.collectAsStateWithLifecycle()
        val selected by vm.groupId.collectAsStateWithLifecycle()
        Column(Modifier.padding(pad)) {
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = Spacing.gutter, vertical = Spacing.xs), horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                SelectChip("Friends", selected == null, { vm.select(null) })
                groups.forEach { g -> SelectChip(g.name, selected == g.id, { vm.select(g.id) }) }
            }
            StateContent(state, onRetry = { vm.refresh() }) { rows ->
                if (rows.isEmpty()) { EmptyState(Icons.Rounded.Leaderboard, "No one to compare yet", "Add friends who share their XP. Resets every Monday."); return@StateContent }
                LazyColumn(contentPadding = PaddingValues(Spacing.gutter), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    itemsIndexed(rows, key = { _, r -> r.uid }) { i, r ->
                        OpCard(Modifier.fillMaxWidth(), color = if (r.isMe) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface, padding = PaddingValues(Spacing.sm)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                Text(when (i) { 0 -> "🥇"; 1 -> "🥈"; 2 -> "🥉"; else -> "${i + 1}" }, Modifier.width(32.dp), style = MaterialTheme.typography.titleMedium)
                                Avatar(r.name, size = 36.dp)
                                Text(asTyped(if (r.isMe) "${r.name} ${tr("(you)")}" else r.name), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                                Text("${r.weeklyXp} XP", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}
