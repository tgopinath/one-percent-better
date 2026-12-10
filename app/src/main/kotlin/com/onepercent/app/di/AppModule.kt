package com.onepercent.app.di

import android.content.Context
import androidx.room.Room
import com.onepercent.app.data.core.SystemTimeProvider
import com.onepercent.app.data.core.TimeProvider
import com.onepercent.app.data.local.ALL_MIGRATIONS
import com.onepercent.app.data.local.AppDatabase
import com.onepercent.domain.logic.InsightEngine
import com.onepercent.domain.logic.RecommendationEngine
import com.onepercent.domain.logic.RuleBasedInsightEngine
import com.onepercent.domain.logic.RuleBasedRecommendationEngine
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides @Singleton
    fun database(@ApplicationContext context: Context): AppDatabase =
        // Real migrations only: never fall back to a destructive migration, users' history must survive updates.
        Room.databaseBuilder(context, AppDatabase::class.java, "onepercent.db").addMigrations(*ALL_MIGRATIONS).build()

    /** Rule-based today. Swap in an AI-backed engine later without touching screens. */
    @Provides @Singleton fun insights(): InsightEngine = RuleBasedInsightEngine()
    @Provides @Singleton fun recommendations(): RecommendationEngine = RuleBasedRecommendationEngine()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class BindingsModule {
    @Binds abstract fun time(impl: SystemTimeProvider): TimeProvider
}
