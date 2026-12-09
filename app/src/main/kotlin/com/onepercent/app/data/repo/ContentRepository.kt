package com.onepercent.app.data.repo

import com.onepercent.app.data.core.TimeProvider
import com.onepercent.app.data.local.AppDatabase
import com.onepercent.app.data.local.BookmarkEntity
import com.onepercent.app.data.local.NotificationEntity
import com.onepercent.domain.content.Article
import com.onepercent.domain.content.Articles
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ContentRepository @Inject constructor(private val db: AppDatabase, private val time: TimeProvider) {
    val articles: List<Article> = Articles.all
    val bookmarks: Flow<Set<String>> = db.bookmarks().observeAll().map { l -> l.map { it.articleId }.toSet() }

    suspend fun toggleBookmark(id: String, bookmarked: Boolean) {
        if (bookmarked) db.bookmarks().remove(id) else db.bookmarks().add(BookmarkEntity(id, time.now().toEpochMilli()))
    }
}

@Singleton
class NotificationRepository @Inject constructor(private val db: AppDatabase, private val time: TimeProvider) {
    fun page(limit: Int): Flow<List<NotificationEntity>> = db.notifications().observePage(limit, 0)
    val unread: Flow<Int> = db.notifications().observeUnread()

    suspend fun add(title: String, message: String, type: String, target: String? = null) {
        db.notifications().insert(NotificationEntity(title = title, message = message, type = type, createdAt = time.now().toEpochMilli(), target = target))
    }

    suspend fun markAllRead() = db.notifications().markAllRead()
    suspend fun markRead(id: Long) = db.notifications().markRead(id)
    suspend fun clear() = db.notifications().clear()
}
