package com.onepercent.app.data.export

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.onepercent.app.data.core.TimeProvider
import com.onepercent.app.data.local.AppDatabase
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/** "Export personal data": everything the app stores about the user, as one JSON file. */
@Singleton
class DataExporter @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: AppDatabase,
    private val time: TimeProvider,
) {
    suspend fun export(): Intent = withContext(Dispatchers.IO) {
        val root = JSONObject()
        root.put("app", "1% Better")
        root.put("exportedAt", time.now().toString())
        db.users().get()?.let { u -> root.put("profile", JSONObject().put("name", u.name).put("email", u.email).put("createdAt", u.createdAt).put("timezone", u.timezone)) }
        root.put("habits", JSONArray(db.habits().getAll().map { h ->
            JSONObject().put("id", h.id).put("title", h.title).put("description", h.description).put("category", h.category)
                .put("frequency", h.frequencyType).put("frequencyValue", h.frequencyValue).put("startDate", h.startDate)
                .put("reminderTime", h.reminderTime).put("difficulty", h.difficulty).put("status", h.status).put("notes", h.notes)
        }))
        root.put("completions", JSONArray(db.completions().getAll().map { c ->
            JSONObject().put("habitId", c.habitId).put("date", c.date).put("time", c.localTime).put("zone", c.zoneId).put("notes", c.notes)
        }))
        root.put("journal", JSONArray(db.journal().getAll().map { j ->
            JSONObject().put("date", j.date).put("mood", j.mood).put("accomplished", j.accomplished).put("learned", j.learned)
                .put("improve", j.improve).put("gratitude", j.gratitude).put("notes", j.notes)
        }))
        root.put("challenges", JSONArray(db.challenges().getAll().map { JSONObject().put("challengeId", it.challengeId).put("date", it.date).put("status", it.status) }))
        root.put("xp", JSONArray(db.xp().getAll().map { JSONObject().put("key", it.key).put("type", it.type).put("amount", it.amount).put("date", it.date) }))
        root.put("achievements", JSONArray(db.achievements().getAll().map { JSONObject().put("id", it.achievementId).put("unlockedAt", it.unlockedAt) }))
        root.put("shields", JSONArray(db.shields().getAll().map { JSONObject().put("name", it.name).put("reason", it.reason).put("festival", it.festival).put("start", it.startDate).put("end", it.endDate) }))

        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(dir, "1percent-better-export-${time.today()}.json")
        file.writeText(root.toString(2))
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        Intent.createChooser(
            Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            },
            "Export your data",
        )
    }
}
