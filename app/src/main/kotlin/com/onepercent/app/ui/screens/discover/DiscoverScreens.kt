package com.onepercent.app.ui.screens.discover

import com.onepercent.app.ui.screens.coach.CoachingCard
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onepercent.app.ui.common.sectionIcon
import com.onepercent.designsystem.component.BodyText
import com.onepercent.designsystem.component.EmptyState
import com.onepercent.designsystem.component.LoadingState
import com.onepercent.designsystem.component.OpCard
import com.onepercent.designsystem.component.OpTopBar
import com.onepercent.designsystem.component.PrimaryButton
import com.onepercent.designsystem.component.SelectChip
import com.onepercent.designsystem.component.Tag
import com.onepercent.designsystem.theme.OnePercentTheme
import com.onepercent.designsystem.theme.Spacing
import com.onepercent.domain.content.Article
import com.onepercent.domain.content.DiscoverSection

@Composable
fun DiscoverScreen(onOpen: (String) -> Unit, contentPadding: PaddingValues, onCoaching: () -> Unit = {}, vm: DiscoverViewModel = hiltViewModel()) {
    val d by vm.state.collectAsStateWithLifecycle()
    val filter by vm.filter.collectAsStateWithLifecycle()
    val only by vm.bookmarkedOnly.collectAsStateWithLifecycle()
    Scaffold(topBar = { OpTopBar("Discover") }, containerColor = MaterialTheme.colorScheme.background) { pad ->
        val data = d ?: run { LoadingState(Modifier.padding(pad)); return@Scaffold }
        LazyColumn(Modifier.padding(top = pad.calculateTopPadding()), contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            item { Box(Modifier.padding(horizontal = Spacing.gutter)) { CoachingCard(onCoaching) } }
            item {
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = Spacing.gutter), horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    SelectChip("All", filter == null && !only, { vm.filter.value = null; vm.bookmarkedOnly.value = false })
                    SelectChip("Saved", only, { vm.bookmarkedOnly.value = !only }, leading = "🔖")
                    DiscoverSection.entries.forEach { s -> SelectChip(s.label, filter == s, { vm.filter.value = if (filter == s) null else s }) }
                }
            }
            if (data.sections.isEmpty()) item {
                EmptyState(Icons.Rounded.BookmarkBorder, if (only) "Nothing saved yet" else "Nothing here", if (only) "Tap the bookmark on any article to keep it here." else "Try another filter.")
            }
            data.sections.forEach { (section, articles) ->
                item(key = section.name) {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        Row(Modifier.padding(horizontal = Spacing.gutter), verticalAlignment = Alignment.CenterVertically) {
                            Icon(sectionIcon(section), null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Text("  ${section.label}", style = MaterialTheme.typography.titleMedium)
                        }
                        LazyRow(contentPadding = PaddingValues(horizontal = Spacing.gutter), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            items(articles, key = { it.id }) { a ->
                                ArticleCard(a, a.id in data.bookmarks, locked = a.premium && !data.isPremium, onClick = { onOpen(a.id) }, onBookmark = { vm.toggleBookmark(a.id, a.id in data.bookmarks) })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArticleCard(a: Article, bookmarked: Boolean, locked: Boolean, onClick: () -> Unit, onBookmark: () -> Unit) {
    OpCard(Modifier.width(260.dp), onClick = onClick) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.fillMaxWidth().size(height = 84.dp, width = 0.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                Icon(sectionIcon(a.section), null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Tag("${a.minutes} min read", OnePercentTheme.colors.textSecondary)
                if (locked) Icon(Icons.Rounded.Lock, "Premium", tint = OnePercentTheme.colors.warning, modifier = Modifier.padding(start = 6.dp).size(16.dp))
                Box(Modifier.weight(1f))
                IconButton(onClick = onBookmark, modifier = Modifier.size(32.dp)) {
                    Icon(if (bookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder, if (bookmarked) "Remove bookmark" else "Bookmark", tint = MaterialTheme.colorScheme.primary)
                }
            }
            Text(a.title, style = MaterialTheme.typography.titleSmall, maxLines = 2)
            Text(a.summary, style = MaterialTheme.typography.bodySmall, color = OnePercentTheme.colors.textSecondary, maxLines = 2)
        }
    }
}

@Composable
fun ArticleScreen(onBack: () -> Unit, onTryHabit: (String) -> Unit, onPremium: () -> Unit, vm: ArticleViewModel = hiltViewModel()) {
    val access by vm.access.collectAsStateWithLifecycle()
    val a = vm.article
    Scaffold(
        topBar = {
            OpTopBar("", onBack) {
                access?.let { ac -> IconButton(onClick = { vm.toggleBookmark(ac.bookmarked) }) { Icon(if (ac.bookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder, "Bookmark") } }
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { pad ->
        if (a == null) { EmptyState(Icons.Rounded.BookmarkBorder, "Article not found", "It may have been removed.", Modifier.padding(pad), "Go back", onBack); return@Scaffold }
        val ac = access ?: run { LoadingState(Modifier.padding(pad)); return@Scaffold }
        Column(Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.gutter, vertical = Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { Tag(a.section.label); Tag("${a.minutes} min read", OnePercentTheme.colors.textSecondary) }
            Text(a.title, style = MaterialTheme.typography.headlineMedium)
            Text(a.summary, style = MaterialTheme.typography.titleMedium, color = OnePercentTheme.colors.textSecondary)
            if (!ac.canRead) {
                Text(a.body.first(), style = MaterialTheme.typography.bodyLarge)
                OpCard(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.primaryContainer) {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        Text("Keep reading with Premium", style = MaterialTheme.typography.titleMedium)
                        PrimaryButton("See Premium", onPremium, Modifier.fillMaxWidth(), icon = Icons.Rounded.WorkspacePremium)
                    }
                }
                return@Column
            }
            a.body.forEach { Text(it, style = MaterialTheme.typography.bodyLarge) }
            OpCard(Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    Text("Try this", style = MaterialTheme.typography.titleMedium)
                    a.tips.forEach { Text("•  $it", style = MaterialTheme.typography.bodyMedium) }
                }
            }
            a.templateId?.let { t -> PrimaryButton("Turn this into a habit", { onTryHabit(t) }, Modifier.fillMaxWidth(), icon = Icons.Rounded.Add) }
        }
    }
}
