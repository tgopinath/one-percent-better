package com.onepercent.app.ui.screens.discover

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.onepercent.app.data.core.TimeProvider
import com.onepercent.app.data.prefs.SettingsStore
import com.onepercent.app.data.repo.ContentRepository
import com.onepercent.app.ui.navigation.ArticleRoute
import com.onepercent.domain.content.Article
import com.onepercent.domain.content.Articles
import com.onepercent.domain.content.DiscoverSection
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DiscoverData(
    val sections: List<Pair<DiscoverSection, List<Article>>>,
    val bookmarks: Set<String>,
    val isPremium: Boolean,
)

@HiltViewModel
class DiscoverViewModel @Inject constructor(
    private val content: ContentRepository,
    settings: SettingsStore,
    private val time: TimeProvider,
) : ViewModel() {
    val filter = MutableStateFlow<DiscoverSection?>(null)
    val bookmarkedOnly = MutableStateFlow(false)

    val state: StateFlow<DiscoverData?> = combine(content.bookmarks, settings.settings, filter, bookmarkedOnly) { b, s, f, only ->
        val list = content.articles.filter { (f == null || it.section == f) && (!only || it.id in b) }
        DiscoverData(
            sections = DiscoverSection.entries.mapNotNull { sec -> list.filter { it.section == sec }.takeIf { it.isNotEmpty() }?.let { sec to it } },
            bookmarks = b,
            isPremium = s.isPremium(time.now()),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun toggleBookmark(id: String, bookmarked: Boolean) = viewModelScope.launch { content.toggleBookmark(id, bookmarked) }
}

@HiltViewModel
class ArticleViewModel @Inject constructor(
    handle: SavedStateHandle,
    private val content: ContentRepository,
    settings: SettingsStore,
    private val time: TimeProvider,
) : ViewModel() {
    val article: Article? = Articles.byId(handle.toRoute<ArticleRoute>().articleId)

    data class Access(val canRead: Boolean, val bookmarked: Boolean, val isPremium: Boolean)

    val access: StateFlow<Access?> = combine(settings.settings, content.bookmarks) { s, b ->
        val a = article ?: return@combine Access(false, false, false)
        val premium = s.isPremium(time.now())
        Access(!a.premium || premium, a.id in b, premium)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun toggleBookmark(bookmarked: Boolean) = viewModelScope.launch { article?.let { content.toggleBookmark(it.id, bookmarked) } }
}
