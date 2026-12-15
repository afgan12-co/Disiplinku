package com.example.widget

import android.content.Context
import android.util.Log
import androidx.glance.appwidget.updateAll
import com.example.data.model.HabitEntity
import com.example.data.model.HabitLogEntity
import com.example.data.model.MotivationalQuote
import com.example.data.model.MotivationalQuotesCatalog
import com.example.data.prefs.UserPreferencesRepository
import com.example.data.prefs.WidgetHabitItem
import com.example.data.prefs.WidgetSnapshot
import com.example.data.remote.DisciplineRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import java.time.LocalDate

object WidgetSyncHelper {
  suspend fun syncFromApp(
    context: Context,
    userId: String,
    habits: List<HabitEntity>,
    logs: List<HabitLogEntity>,
    streakDays: Int,
    quote: MotivationalQuote,
  ) {
    val todayKey = LocalDate.now().toString()
    val activeHabits = habits.filter { !it.archived }
    val completedSet = logs
      .filter { it.dateKey == todayKey && it.completed }
      .map { it.habitId }
      .toSet()

    val widgetItems = activeHabits
      .sortedBy { it.slotEnum.ordinal }
      .take(5)
      .map { habit ->
        WidgetHabitItem(
          id = habit.id,
          title = habit.title,
          timeSlotLabel = habit.slotEnum.label,
          completed = habit.id in completedSet,
        )
      }

    val snapshot = WidgetSnapshot(
      userId = userId,
      dateKey = todayKey,
      completedCount = activeHabits.count { it.id in completedSet },
      totalCount = activeHabits.size,
      streakDays = streakDays,
      quoteText = quote.text,
      quoteAuthor = quote.author,
      items = widgetItems,
    )

    UserPreferencesRepository(context).saveWidgetSnapshot(snapshot)
    try {
      DisiplinWidget().updateAll(context)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w("DisiplinWidget", "Widget updateAll failed: ${e.message}")
    }
  }

  suspend fun clearOnSignOut(context: Context) {
    UserPreferencesRepository(context).clearWidgetSnapshot()
    try {
      DisiplinWidget().updateAll(context)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w("DisiplinWidget", "Widget clear failed: ${e.message}")
    }
  }

  suspend fun toggleHabitFromWidget(context: Context, habitId: String) {
    val prefsRepo = UserPreferencesRepository(context)
    val current = prefsRepo.getWidgetSnapshot()
    val target = current.items.firstOrNull { it.id == habitId } ?: return
    val newCompleted = !target.completed

    val updatedItems = current.items.map {
      if (it.id == habitId) it.copy(completed = newCompleted) else it
    }
    val delta = if (newCompleted) 1 else -1
    val updatedSnapshot = current.copy(
      completedCount = (current.completedCount + delta).coerceIn(0, current.totalCount),
      items = updatedItems,
    )

    prefsRepo.saveWidgetSnapshot(updatedSnapshot)
    try {
      DisiplinWidget().updateAll(context)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w("DisiplinWidget", "Widget updateAll failed: ${e.message}")
    }

    val currentUid = try {
      Firebase.auth.currentUser?.uid
    } catch (_: Exception) {
      null
    }
    if (!currentUid.isNullOrBlank() && currentUid == current.userId) {
      DisciplineRepository(context).toggleHabitLog(
        userId = currentUid,
        habitId = habitId,
        dateKey = current.dateKey,
        completed = newCompleted,
      )
    }
  }

  suspend fun cycleQuoteFromWidget(context: Context) {
    val prefsRepo = UserPreferencesRepository(context)
    val nextOffset = prefsRepo.incrementQuoteOffset()
    val settings = prefsRepo.getCurrentReminderSettings()
    val nextQuote = MotivationalQuotesCatalog.quoteFor(
      offset = nextOffset,
      preferredCategory = settings.preferredQuoteCategory,
    )
    val current = prefsRepo.getWidgetSnapshot()
    val updated = current.copy(
      quoteText = nextQuote.text,
      quoteAuthor = nextQuote.author,
    )
    prefsRepo.saveWidgetSnapshot(updated)
    try {
      DisiplinWidget().updateAll(context)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w("DisiplinWidget", "Widget quote update failed: ${e.message}")
    }
  }
}
