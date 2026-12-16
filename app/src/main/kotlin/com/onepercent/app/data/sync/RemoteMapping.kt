package com.onepercent.app.data.sync

import com.onepercent.app.data.local.CompletionEntity
import com.onepercent.app.data.local.CustomChallengeEntity
import com.onepercent.app.data.local.HabitEntity
import com.onepercent.app.data.local.JournalEntity
import com.onepercent.app.data.local.StreakShieldEntity
import com.onepercent.app.data.local.UserChallengeEntity

/*
 * Firestore document shapes. Field names match the collections in docs/PLAN.md and the
 * security rules in firebase/firestore.rules. XP, achievements, daily_progress and
 * entitlements are never written by the app; Cloud Functions derive them.
 */

private fun Map<String, Any?>.s(k: String) = this[k] as? String ?: ""
private fun Map<String, Any?>.sn(k: String) = this[k] as? String
private fun Map<String, Any?>.l(k: String) = (this[k] as? Number)?.toLong() ?: 0L
private fun Map<String, Any?>.i(k: String) = (this[k] as? Number)?.toInt()
private fun Map<String, Any?>.b(k: String) = this[k] as? Boolean ?: false

object RemoteMapping {
    /**
     * Streak shields travel as a list inside users/{uid}.preferences.shields (the owner may write
     * `preferences`; no new collection or rule needed). Cloud Functions re-check the allowance
     * before honouring them, so editing this list can't stretch it.
     */
    fun shield(e: StreakShieldEntity): Map<String, Any?> = mapOf(
        "id" to e.id, "name" to e.name, "reason" to e.reason, "festival" to e.festival, "start" to e.startDate, "end" to e.endDate,
        "createdOn" to e.createdOn, "themed" to e.themedChallenges, "createdAt" to e.createdAt, "updatedAt" to e.updatedAt, "deleted" to e.deleted,
    )

    fun shield(m: Map<String, Any?>): StreakShieldEntity? {
        val id = m.sn("id") ?: return null
        val start = m.sn("start") ?: return null
        val end = m.sn("end") ?: return null
        return StreakShieldEntity(
            id = id, name = m.s("name").take(40), reason = m.s("reason"), festival = m.sn("festival"), startDate = start, endDate = end,
            createdOn = m.sn("createdOn") ?: start, themedChallenges = m.b("themed"), createdAt = m.l("createdAt"), updatedAt = m.l("updatedAt"),
            deleted = m.b("deleted"), dirty = false,
        )
    }

    @Suppress("UNCHECKED_CAST")
    fun shields(raw: Any?): List<StreakShieldEntity> = (raw as? List<*>).orEmpty().mapNotNull { (it as? Map<String, Any?>)?.let(::shield) }

    fun habit(e: HabitEntity): Map<String, Any?> = mapOf(
        "habitId" to e.id, "userId" to e.userId, "title" to e.title, "description" to e.description,
        "category" to e.category, "icon" to e.icon, "color" to e.color, "frequencyType" to e.frequencyType,
        "frequencyValue" to e.frequencyValue, "startDate" to e.startDate, "reminderTime" to e.reminderTime,
        "weeklyTarget" to e.weeklyTarget, "difficulty" to e.difficulty, "status" to e.status, "notes" to e.notes,
        "pausedRanges" to e.pausedRanges, "archivedOn" to e.archivedOn, "sortOrder" to e.sortOrder,
        "createdAt" to e.createdAt, "updatedAt" to e.updatedAt, "deleted" to e.deleted,
        // Optional (v3). The habits rule doesn't restrict keys, so no rules change is needed.
        "timerMinutes" to e.timerMinutes,
    )

    fun habit(m: Map<String, Any?>) = HabitEntity(
        id = m.s("habitId"), userId = m.s("userId"), title = m.s("title"), description = m.s("description"),
        category = m.s("category"), icon = m.s("icon"), color = m.l("color"), frequencyType = m.s("frequencyType"),
        frequencyValue = m.s("frequencyValue"), startDate = m.s("startDate"), reminderTime = m.sn("reminderTime"),
        weeklyTarget = m.i("weeklyTarget"), difficulty = m.s("difficulty"), status = m.s("status"), notes = m.s("notes"),
        pausedRanges = m.s("pausedRanges"), archivedOn = m.sn("archivedOn"), sortOrder = m.i("sortOrder") ?: 0,
        createdAt = m.l("createdAt"), updatedAt = m.l("updatedAt"), deleted = m.b("deleted"), dirty = false,
        timerMinutes = m.i("timerMinutes")?.takeIf { it in 1..240 },
    )

    fun completionDocId(uid: String, e: CompletionEntity) = "${uid}_${e.id}"

    fun completion(e: CompletionEntity): Map<String, Any?> = mapOf(
        "completionId" to e.id, "userId" to e.userId, "habitId" to e.habitId, "completionDate" to e.date,
        "completedAt" to e.completedAt, "localTime" to e.localTime, "zoneId" to e.zoneId, "notes" to e.notes,
        "updatedAt" to e.updatedAt, "deleted" to e.deleted,
    )

    fun completion(m: Map<String, Any?>) = CompletionEntity(
        id = m.s("completionId"), habitId = m.s("habitId"), userId = m.s("userId"), date = m.s("completionDate"),
        completedAt = m.l("completedAt"), localTime = m.s("localTime"), zoneId = m.s("zoneId"), xpEarned = 0,
        notes = m.s("notes"), updatedAt = m.l("updatedAt"), deleted = m.b("deleted"), dirty = false,
    )

    fun journal(e: JournalEntity): Map<String, Any?> = mapOf(
        "entryId" to e.id, "userId" to e.userId, "date" to e.date, "mood" to e.mood, "accomplished" to e.accomplished,
        "learned" to e.learned, "improve" to e.improve, "gratitude" to e.gratitude, "content" to e.notes,
        "createdAt" to e.createdAt, "updatedAt" to e.updatedAt, "deleted" to e.deleted,
    )

    fun journal(m: Map<String, Any?>) = JournalEntity(
        id = m.s("entryId"), userId = m.s("userId"), date = m.s("date"), mood = m.sn("mood"), accomplished = m.s("accomplished"),
        learned = m.s("learned"), improve = m.s("improve"), gratitude = m.s("gratitude"), notes = m.s("content"),
        createdAt = m.l("createdAt"), updatedAt = m.l("updatedAt"), deleted = m.b("deleted"), dirty = false,
    )

    fun userChallenge(uid: String, e: UserChallengeEntity): Map<String, Any?> = mapOf(
        "id" to e.id, "userId" to uid, "challengeId" to e.challengeId, "date" to e.date, "status" to e.status,
        "startedAt" to e.at, "completedAt" to if (e.status == "COMPLETED") e.at else null, "updatedAt" to e.updatedAt,
    )

    fun userChallenge(m: Map<String, Any?>) = UserChallengeEntity(
        id = m.s("id"), challengeId = m.s("challengeId"), date = m.s("date"), status = m.s("status"),
        at = m.l("startedAt"), updatedAt = m.l("updatedAt"), dirty = false,
    )

    fun customChallenge(uid: String, e: CustomChallengeEntity): Map<String, Any?> = mapOf(
        "id" to e.id, "userId" to uid, "title" to e.title, "description" to e.description, "category" to e.category,
        "minutes" to e.minutes, "difficulty" to e.difficulty, "instructions" to e.instructions,
        "createdAt" to e.createdAt, "updatedAt" to e.updatedAt, "deleted" to e.deleted,
    )
}
