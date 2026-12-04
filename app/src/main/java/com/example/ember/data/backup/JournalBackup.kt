package com.example.ember.data.backup

import android.content.Context
import android.net.Uri
import com.example.ember.audio.transcription.TranscriptionWorker
import com.example.ember.data.local.dao.IntentionDao
import com.example.ember.data.local.dao.JournalEntryDao
import com.example.ember.data.local.dao.TaskDao
import com.example.ember.data.local.entity.IntentionEntity
import com.example.ember.data.local.entity.JournalEntryEntity
import com.example.ember.data.local.entity.TaskEntity
import com.example.ember.data.model.Task
import com.example.ember.data.model.TranscriptionStatus
import com.example.ember.reminders.ReminderWorker
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Export / Import of the whole journal as one .zip file the user saves wherever they like
 * (Drive, a USB stick, another phone). This is how people keep their journal when they change
 * phones — Google's automatic backup leaves the audio out (it's capped at 25 MB).
 *
 * Inside the zip:
 *   ember-backup.json   entries, tasks and intentions (what Import reads)
 *   journal.md          the same entries as readable text
 *   audio/<file>        the original recordings
 */
@Singleton
class JournalBackup @Inject constructor(
    @ApplicationContext private val context: Context,
    private val entries: JournalEntryDao,
    private val tasks: TaskDao,
    private val intentions: IntentionDao
) {

    /** Writes the backup to [uri] (from the system "save file" picker). Returns how many entries were saved. */
    suspend fun export(uri: Uri): Int = withContext(Dispatchers.IO) {
        val allEntries = entries.getAllOnce()
        val output = context.contentResolver.openOutputStream(uri) ?: error("Can't write to that location")
        ZipOutputStream(output.buffered()).use { zip ->
            zip.putNextEntry(ZipEntry(JSON_NAME))
            zip.write(toJson(allEntries, tasks.getAllOnce(), intentions.getAllOnce()).toString(2).toByteArray())
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("journal.md"))
            zip.write(toMarkdown(allEntries).toByteArray())
            zip.closeEntry()

            allEntries.mapNotNull { it.audioPath?.let(::File) }.filter { it.exists() }.forEach { file ->
                zip.putNextEntry(ZipEntry("audio/${file.name}"))
                file.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
        allEntries.size
    }

    /**
     * Reads a backup made by [export]. Adds what isn't on this phone yet and never overwrites:
     * importing the same file twice is harmless. Returns how many entries were added.
     */
    suspend fun import(uri: Uri): Int = withContext(Dispatchers.IO) {
        val recordingsDir = File(context.filesDir, "recordings").apply { mkdirs() }
        var json: JSONObject? = null

        val input = context.contentResolver.openInputStream(uri) ?: error("Can't read that file")
        ZipInputStream(input.buffered()).use { zip ->
            while (true) {
                val item = zip.nextEntry ?: break
                when {
                    item.name == JSON_NAME -> json = JSONObject(zip.readBytes().decodeToString())
                    item.name.startsWith("audio/") && !item.isDirectory -> {
                        // Only the bare file name is used, so a crafted zip can't write outside our folder.
                        val target = File(recordingsDir, File(item.name).name)
                        if (!target.exists()) target.outputStream().use { zip.copyTo(it) }
                    }
                }
            }
        }
        val backup = json ?: error("This isn't an Ember backup")

        var added = 0
        backup.getJSONArray("entries").forEachObject { o ->
            if (entries.getEntryByIdOnce(o.getString("id")) != null) return@forEachObject
            val audio = o.optStringOrNull("audioFile")?.let { File(recordingsDir, it) }?.takeIf { it.exists() }
            val status = o.optString("transcriptionStatus", TranscriptionStatus.DONE)
            val entity = JournalEntryEntity(
                id = o.getString("id"),
                createdAt = Instant.ofEpochMilli(o.getLong("createdAt")),
                title = o.optStringOrNull("title"),
                transcript = o.optString("transcript"),
                audioPath = audio?.absolutePath,
                durationSeconds = o.optInt("durationSeconds"),
                tags = o.optJSONArray("tags")?.strings() ?: emptyList(),
                isGratitude = o.optBoolean("isGratitude"),
                isEdited = o.optBoolean("isEdited"),
                transcriptionStatus = status
            )
            entries.insertEntry(entity)
            if (status == TranscriptionStatus.PENDING && audio != null) TranscriptionWorker.enqueue(context, entity.id)
            added++
        }

        val existingTaskIds = tasks.getAllOnce().map { it.id }.toSet()
        backup.optJSONArray("tasks")?.forEachObject { o ->
            if (o.getString("id") in existingTaskIds) return@forEachObject
            val task = TaskEntity(
                id = o.getString("id"),
                title = o.getString("title"),
                dueAt = o.optLongOrNull("dueAt")?.let(Instant::ofEpochMilli),
                isReminder = o.optBoolean("isReminder"),
                isDone = o.optBoolean("isDone"),
                sourceEntryId = o.optStringOrNull("sourceEntryId"),
                createdAt = Instant.ofEpochMilli(o.getLong("createdAt")),
                calendarKey = null   // calendar tasks are rebuilt from this phone's calendar
            )
            tasks.insert(task)
            if (task.isReminder && !task.isDone && task.dueAt?.isAfter(Instant.now()) == true) {
                ReminderWorker.schedule(context, Task(id = task.id, title = task.title, dueAt = task.dueAt, isReminder = true))
            }
        }

        val existingIntentionIds = intentions.getAllOnce().map { it.id }.toSet()
        backup.optJSONArray("intentions")?.forEachObject { o ->
            if (o.getString("id") in existingIntentionIds) return@forEachObject
            intentions.insertIntention(
                IntentionEntity(
                    id = o.getString("id"),
                    title = o.getString("title"),
                    createdAt = Instant.ofEpochMilli(o.getLong("createdAt")),
                    isArchived = o.optBoolean("isArchived")
                )
            )
        }
        added
    }

    // --- JSON ---

    private fun toJson(all: List<JournalEntryEntity>, allTasks: List<TaskEntity>, allIntentions: List<IntentionEntity>) =
        JSONObject()
            .put("format", "ember-backup")
            .put("version", 1)
            .put("exportedAt", System.currentTimeMillis())
            .put("entries", JSONArray(all.map { e ->
                JSONObject()
                    .put("id", e.id)
                    .put("createdAt", e.createdAt.toEpochMilli())
                    .put("title", e.title)
                    .put("transcript", e.transcript)
                    .put("audioFile", e.audioPath?.let { File(it).name })
                    .put("durationSeconds", e.durationSeconds)
                    .put("tags", JSONArray(e.tags))
                    .put("isGratitude", e.isGratitude)
                    .put("isEdited", e.isEdited)
                    .put("transcriptionStatus", e.transcriptionStatus)
            }))
            .put("tasks", JSONArray(allTasks.filter { it.calendarKey == null }.map { t ->
                JSONObject()
                    .put("id", t.id)
                    .put("title", t.title)
                    .put("dueAt", t.dueAt?.toEpochMilli())
                    .put("isReminder", t.isReminder)
                    .put("isDone", t.isDone)
                    .put("sourceEntryId", t.sourceEntryId)
                    .put("createdAt", t.createdAt.toEpochMilli())
            }))
            .put("intentions", JSONArray(allIntentions.map { i ->
                JSONObject()
                    .put("id", i.id)
                    .put("title", i.title)
                    .put("createdAt", i.createdAt.toEpochMilli())
                    .put("isArchived", i.isArchived)
            }))

    private fun toMarkdown(all: List<JournalEntryEntity>): String = buildString {
        val format = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy, HH:mm")
        appendLine("# My Ember journal")
        appendLine()
        all.forEach { e ->
            appendLine("## ${e.createdAt.atZone(ZoneId.systemDefault()).format(format)}${e.title?.let { " — $it" } ?: ""}")
            if (e.tags.isNotEmpty()) appendLine("_${e.tags.joinToString(", ")}_")
            appendLine()
            appendLine(e.transcript.ifBlank { "(no transcript)" })
            appendLine()
        }
    }

    private inline fun JSONArray.forEachObject(action: (JSONObject) -> Unit) {
        for (i in 0 until length()) action(getJSONObject(i))
    }

    private fun JSONArray.strings(): List<String> = (0 until length()).map { getString(it) }

    // org.json turns a missing value into "" or 0; these give null instead.
    private fun JSONObject.optStringOrNull(key: String): String? = if (isNull(key)) null else optString(key)
    private fun JSONObject.optLongOrNull(key: String): Long? = if (isNull(key)) null else optLong(key)

    companion object {
        private const val JSON_NAME = "ember-backup.json"
    }
}
