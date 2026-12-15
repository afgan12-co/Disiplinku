package com.example.notifications

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.data.prefs.ReminderSettings
import java.time.Duration
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

object ReminderScheduler {
  private const val WORK_MORNING = "disiplinku_morning_reminder"
  private const val WORK_EVENING = "disiplinku_evening_reminder"

  fun scheduleReminders(context: Context, settings: ReminderSettings) {
    val workManager = WorkManager.getInstance(context.applicationContext)

    if (settings.morningEnabled) {
      val delayMinutes = computeDelayMinutes(settings.morningHour, settings.morningMinute)
      val request = OneTimeWorkRequestBuilder<ReminderWorker>()
        .setInitialDelay(delayMinutes, TimeUnit.MINUTES)
        .setInputData(workDataOf(ReminderWorker.KEY_REMINDER_TYPE to ReminderWorker.TYPE_MORNING))
        .build()
      workManager.enqueueUniqueWork(WORK_MORNING, ExistingWorkPolicy.REPLACE, request)
    } else {
      workManager.cancelUniqueWork(WORK_MORNING)
    }

    if (settings.eveningEvalEnabled) {
      val delayMinutes = computeDelayMinutes(settings.eveningHour, settings.eveningMinute)
      val request = OneTimeWorkRequestBuilder<ReminderWorker>()
        .setInitialDelay(delayMinutes, TimeUnit.MINUTES)
        .setInputData(workDataOf(ReminderWorker.KEY_REMINDER_TYPE to ReminderWorker.TYPE_EVENING))
        .build()
      workManager.enqueueUniqueWork(WORK_EVENING, ExistingWorkPolicy.REPLACE, request)
    } else {
      workManager.cancelUniqueWork(WORK_EVENING)
    }
  }

  internal fun computeDelayMinutes(targetHour: Int, targetMinute: Int): Long {
    val now = ZonedDateTime.now()
    var nextRun = now
      .withHour(targetHour.coerceIn(0, 23))
      .withMinute(targetMinute.coerceIn(0, 59))
      .withSecond(0)
      .withNano(0)
    if (!nextRun.isAfter(now)) {
      nextRun = nextRun.plusDays(1)
    }
    return Duration.between(now, nextRun).toMinutes().coerceAtLeast(1L)
  }
}
