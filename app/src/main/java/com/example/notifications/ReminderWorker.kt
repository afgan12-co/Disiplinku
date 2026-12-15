package com.example.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.model.MotivationalQuotesCatalog
import com.example.data.prefs.UserPreferencesRepository

class ReminderWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

  override suspend fun doWork(): Result {
    val type = inputData.getString(KEY_REMINDER_TYPE) ?: TYPE_MORNING
    val isEvening = type == TYPE_EVENING

    val prefsRepo = UserPreferencesRepository(applicationContext)
    val settings = prefsRepo.getCurrentReminderSettings()
    val quoteOffset = prefsRepo.getCurrentQuoteOffset()
    val snapshot = prefsRepo.getWidgetSnapshot()
    val quote = MotivationalQuotesCatalog.quoteFor(
      offset = quoteOffset,
      preferredCategory = settings.preferredQuoteCategory,
    )

    val pendingCount = (snapshot.totalCount - snapshot.completedCount).coerceAtLeast(0)
    NotificationHelper.showMotivationNotification(
      context = applicationContext,
      quote = quote,
      isEveningEval = isEvening,
      pendingHabitCount = pendingCount,
    )

    // Schedule next day's reminder automatically
    ReminderScheduler.scheduleReminders(applicationContext, settings)
    return Result.success()
  }

  companion object {
    const val KEY_REMINDER_TYPE = "reminder_type"
    const val TYPE_MORNING = "MORNING"
    const val TYPE_EVENING = "EVENING"
  }
}
