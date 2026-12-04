package com.example.ember.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.ember.ui.navigation.Screen
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters
import java.util.concurrent.TimeUnit

/**
 * The two optional journaling nudges from Settings:
 *  - Daily gratitude nudge, at the time the user picked.
 *  - Weekly review, Sunday evening.
 *
 * They're gentle prompts, not alarms, so WorkManager's "about then" timing is good enough
 * (it may arrive a few minutes late when the phone is dozing). It survives reboots for free.
 */
class NudgeWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        when (inputData.getString(KEY_KIND)) {
            KIND_GRATITUDE -> Notifications.show(
                applicationContext, id = 2001, channel = Notifications.CHANNEL_NUDGES,
                title = "A moment of gratitude",
                text = "What's one good thing from today?",
                openRoute = Screen.GratitudePrompt.route
            )
            KIND_WEEKLY -> Notifications.show(
                applicationContext, id = 2002, channel = Notifications.CHANNEL_NUDGES,
                title = "Your week in Ember",
                text = "Take a minute to look back on this week.",
                openRoute = Screen.WeeklySummary.route
            )
        }
        return Result.success()
    }

    companion object {
        private const val KEY_KIND = "kind"
        private const val KIND_GRATITUDE = "gratitude"
        private const val KIND_WEEKLY = "weekly"
        private const val WORK_GRATITUDE = "nudge-gratitude"
        private const val WORK_WEEKLY = "nudge-weekly"

        /** [time] is "HH:mm". Call again whenever the switch or the time changes. */
        fun scheduleGratitude(context: Context, enabled: Boolean, time: String) {
            val wm = WorkManager.getInstance(context)
            if (!enabled) { wm.cancelUniqueWork(WORK_GRATITUDE); return }
            val at = runCatching { LocalTime.parse(time) }.getOrDefault(LocalTime.of(21, 0))
            val now = LocalDateTime.now()
            var next = now.with(at)
            if (!next.isAfter(now)) next = next.plusDays(1)
            schedule(context, WORK_GRATITUDE, KIND_GRATITUDE, Duration.between(now, next), repeatDays = 1)
        }

        fun scheduleWeeklyReview(context: Context, enabled: Boolean) {
            val wm = WorkManager.getInstance(context)
            if (!enabled) { wm.cancelUniqueWork(WORK_WEEKLY); return }
            val now = LocalDateTime.now()
            var next = now.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY)).with(LocalTime.of(19, 0))
            if (!next.isAfter(now)) next = next.plusWeeks(1)
            schedule(context, WORK_WEEKLY, KIND_WEEKLY, Duration.between(now, next), repeatDays = 7)
        }

        private fun schedule(context: Context, name: String, kind: String, firstDelay: Duration, repeatDays: Long) {
            val request = PeriodicWorkRequestBuilder<NudgeWorker>(repeatDays, TimeUnit.DAYS)
                .setInitialDelay(firstDelay.toMillis(), TimeUnit.MILLISECONDS)
                .setInputData(workDataOf(KEY_KIND to kind))
                .build()
            // Replace any old schedule so a new time takes effect.
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(name, ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE, request)
        }
    }
}
