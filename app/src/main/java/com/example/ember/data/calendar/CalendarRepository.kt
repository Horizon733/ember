package com.example.ember.data.calendar

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton

data class CalendarEvent(val eventId: Long, val title: String, val start: Instant, val allDay: Boolean) {
    /** One occurrence of an event. A repeating event has one key per occurrence. */
    val key: String get() = "$eventId@${start.toEpochMilli()}"
}

/**
 * Reads the phone's own calendar (whatever accounts are synced to it) through Android's
 * CalendarContract. Read-only, on-device — the agent never sees anything leave the phone.
 */
@Singleton
class CalendarRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    val hasPermission: Boolean
        get() = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED

    /** Events from now until [days] days ahead, soonest first. Empty if permission isn't granted. */
    suspend fun upcomingEvents(days: Long = 7, limit: Int = 200): List<CalendarEvent> {
        val now = Instant.now()
        return eventsBetween(now, now.plus(days, ChronoUnit.DAYS), limit)
    }

    /** Everything on one calendar day, e.g. for "what's happening on 14th Dec?". */
    suspend fun eventsOn(date: java.time.LocalDate): List<CalendarEvent> {
        val zone = java.time.ZoneId.systemDefault()
        return eventsBetween(date.atStartOfDay(zone).toInstant(), date.plusDays(1).atStartOfDay(zone).toInstant(), 50)
            .filter { it.start.atZone(zone).toLocalDate() == date }
    }

    private suspend fun eventsBetween(from: Instant, to: Instant, limit: Int): List<CalendarEvent> = withContext(Dispatchers.IO) {
        if (!hasPermission) return@withContext emptyList()
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also {
            ContentUris.appendId(it, from.toEpochMilli())
            ContentUris.appendId(it, to.toEpochMilli())
        }.build()
        val projection = arrayOf(
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.EVENT_ID
        )
        val events = mutableListOf<CalendarEvent>()
        context.contentResolver.query(uri, projection, null, null, "${CalendarContract.Instances.BEGIN} ASC")?.use { c ->
            while (c.moveToNext() && events.size < limit) {
                val title = c.getString(0)?.takeIf { it.isNotBlank() } ?: continue
                val allDay = c.getInt(2) == 1
                var start = Instant.ofEpochMilli(c.getLong(1))
                // All-day events are stored at midnight UTC (05:30 in India). Use the local day instead.
                if (allDay) start = start.atZone(java.time.ZoneOffset.UTC).toLocalDate()
                    .atStartOfDay(java.time.ZoneId.systemDefault()).toInstant()
                events += CalendarEvent(c.getLong(3), title, start, allDay)
            }
        }
        events
    }
}
