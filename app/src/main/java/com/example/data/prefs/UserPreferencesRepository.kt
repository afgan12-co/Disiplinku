package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.MotivationalQuotesCatalog
import com.example.data.model.QuoteCategory
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "disiplinku_prefs")

data class ReminderSettings(
  val morningEnabled: Boolean = true,
  val morningHour: Int = 6,
  val morningMinute: Int = 30,
  val eveningEvalEnabled: Boolean = true,
  val eveningHour: Int = 20,
  val eveningMinute: Int = 30,
  val preferredQuoteCategory: QuoteCategory? = null,
)

data class WidgetHabitItem(
  val id: String,
  val title: String,
  val timeSlotLabel: String,
  val completed: Boolean,
)

data class WidgetSnapshot(
  val userId: String = "",
  val dateKey: String = LocalDate.now().toString(),
  val completedCount: Int = 0,
  val totalCount: Int = 0,
  val streakDays: Int = 0,
  val quoteText: String = MotivationalQuotesCatalog.quoteFor().text,
  val quoteAuthor: String = MotivationalQuotesCatalog.quoteFor().author,
  val items: List<WidgetHabitItem> = emptyList(),
)

class UserPreferencesRepository(private val context: Context) {
  private val appContext = context.applicationContext

  val themeModeFlow: Flow<ThemeMode> = appContext.dataStore.data.map { prefs ->
    ThemeMode.fromRaw(prefs[KEY_THEME_MODE])
  }

  val reminderSettingsFlow: Flow<ReminderSettings> = appContext.dataStore.data.map { prefs ->
    val categoryRaw = prefs[KEY_QUOTE_CATEGORY]
    ReminderSettings(
      morningEnabled = prefs[KEY_MORNING_ENABLED] ?: true,
      morningHour = prefs[KEY_MORNING_HOUR] ?: 6,
      morningMinute = prefs[KEY_MORNING_MINUTE] ?: 30,
      eveningEvalEnabled = prefs[KEY_EVENING_ENABLED] ?: true,
      eveningHour = prefs[KEY_EVENING_HOUR] ?: 20,
      eveningMinute = prefs[KEY_EVENING_MINUTE] ?: 30,
      preferredQuoteCategory = QuoteCategory.entries.firstOrNull { it.name == categoryRaw },
    )
  }

  val quoteOffsetFlow: Flow<Int> = appContext.dataStore.data.map { prefs ->
    prefs[KEY_QUOTE_OFFSET] ?: 0
  }

  val widgetSnapshotFlow: Flow<WidgetSnapshot> = appContext.dataStore.data.map { prefs ->
    parseWidgetSnapshot(prefs[KEY_WIDGET_SNAPSHOT])
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    appContext.dataStore.edit { prefs ->
      prefs[KEY_THEME_MODE] = mode.name
    }
  }

  suspend fun updateMorningReminder(enabled: Boolean, hour: Int, minute: Int) {
    appContext.dataStore.edit { prefs ->
      prefs[KEY_MORNING_ENABLED] = enabled
      prefs[KEY_MORNING_HOUR] = hour.coerceIn(0, 23)
      prefs[KEY_MORNING_MINUTE] = minute.coerceIn(0, 59)
    }
  }

  suspend fun updateEveningEvalReminder(enabled: Boolean, hour: Int, minute: Int) {
    appContext.dataStore.edit { prefs ->
      prefs[KEY_EVENING_ENABLED] = enabled
      prefs[KEY_EVENING_HOUR] = hour.coerceIn(0, 23)
      prefs[KEY_EVENING_MINUTE] = minute.coerceIn(0, 59)
    }
  }

  suspend fun setPreferredQuoteCategory(category: QuoteCategory?) {
    appContext.dataStore.edit { prefs ->
      if (category == null) prefs.remove(KEY_QUOTE_CATEGORY)
      else prefs[KEY_QUOTE_CATEGORY] = category.name
    }
  }

  suspend fun incrementQuoteOffset(): Int {
    var nextOffset = 0
    appContext.dataStore.edit { prefs ->
      nextOffset = (prefs[KEY_QUOTE_OFFSET] ?: 0) + 1
      prefs[KEY_QUOTE_OFFSET] = nextOffset
    }
    return nextOffset
  }

  suspend fun getCurrentReminderSettings(): ReminderSettings = reminderSettingsFlow.first()

  suspend fun getCurrentQuoteOffset(): Int = quoteOffsetFlow.first()

  suspend fun getWidgetSnapshot(): WidgetSnapshot = widgetSnapshotFlow.first()

  suspend fun saveWidgetSnapshot(snapshot: WidgetSnapshot) {
    val json = serializeWidgetSnapshot(snapshot)
    appContext.dataStore.edit { prefs ->
      prefs[KEY_WIDGET_SNAPSHOT] = json
    }
  }

  suspend fun clearWidgetSnapshot() {
    appContext.dataStore.edit { prefs ->
      prefs.remove(KEY_WIDGET_SNAPSHOT)
    }
  }

  private fun serializeWidgetSnapshot(snapshot: WidgetSnapshot): String {
    val arr = JSONArray()
    snapshot.items.take(5).forEach { item ->
      arr.put(
        JSONObject().apply {
          put("id", item.id)
          put("title", item.title)
          put("timeSlotLabel", item.timeSlotLabel)
          put("completed", item.completed)
        }
      )
    }
    return JSONObject().apply {
      put("userId", snapshot.userId)
      put("dateKey", snapshot.dateKey)
      put("completedCount", snapshot.completedCount)
      put("totalCount", snapshot.totalCount)
      put("streakDays", snapshot.streakDays)
      put("quoteText", snapshot.quoteText)
      put("quoteAuthor", snapshot.quoteAuthor)
      put("items", arr)
    }.toString()
  }

  private fun parseWidgetSnapshot(raw: String?): WidgetSnapshot {
    if (raw.isNullOrBlank()) return WidgetSnapshot()
    return try {
      val obj = JSONObject(raw)
      val arr = obj.optJSONArray("items") ?: JSONArray()
      val list = buildList {
        for (i in 0 until arr.length()) {
          val itemObj = arr.optJSONObject(i) ?: continue
          add(
            WidgetHabitItem(
              id = itemObj.optString("id"),
              title = itemObj.optString("title"),
              timeSlotLabel = itemObj.optString("timeSlotLabel"),
              completed = itemObj.optBoolean("completed"),
            )
          )
        }
      }
      WidgetSnapshot(
        userId = obj.optString("userId"),
        dateKey = obj.optString("dateKey", LocalDate.now().toString()),
        completedCount = obj.optInt("completedCount", 0),
        totalCount = obj.optInt("totalCount", 0),
        streakDays = obj.optInt("streakDays", 0),
        quoteText = obj.optString("quoteText", MotivationalQuotesCatalog.quoteFor().text),
        quoteAuthor = obj.optString("quoteAuthor", MotivationalQuotesCatalog.quoteFor().author),
        items = list,
      )
    } catch (_: Exception) {
      WidgetSnapshot()
    }
  }

  private companion object {
    val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
    val KEY_MORNING_ENABLED = booleanPreferencesKey("morning_reminder_enabled")
    val KEY_MORNING_HOUR = intPreferencesKey("morning_reminder_hour")
    val KEY_MORNING_MINUTE = intPreferencesKey("morning_reminder_minute")
    val KEY_EVENING_ENABLED = booleanPreferencesKey("evening_eval_enabled")
    val KEY_EVENING_HOUR = intPreferencesKey("evening_eval_hour")
    val KEY_EVENING_MINUTE = intPreferencesKey("evening_eval_minute")
    val KEY_QUOTE_CATEGORY = stringPreferencesKey("preferred_quote_category")
    val KEY_QUOTE_OFFSET = intPreferencesKey("quote_offset")
    val KEY_WIDGET_SNAPSHOT = stringPreferencesKey("widget_snapshot_json")
  }
}
