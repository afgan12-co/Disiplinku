package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class TimeOfDaySlot(val label: String, val subtitle: String) {
  PAGI("Pagi", "05.00 – 11.00"),
  SIANG("Siang", "11.00 – 15.00"),
  SORE("Sore", "15.00 – 18.30"),
  MALAM("Malam", "18.30 – 23.00");

  companion object {
    fun fromRaw(raw: String?): TimeOfDaySlot =
      entries.firstOrNull { it.name == raw } ?: PAGI
  }
}

enum class HabitIconType(val label: String) {
  CHECK("Disiplin"),
  BOOK("Belajar"),
  FITNESS("Olahraga"),
  WATER("Hidrasi"),
  MEDITATE("Tenang"),
  CODE("Fokus Kerja"),
  PRAY("Ibadah"),
  SLEEP("Tidur Teratur");

  companion object {
    fun fromRaw(raw: String?): HabitIconType =
      entries.firstOrNull { it.name == raw } ?: CHECK
  }
}

enum class MoodOption(val label: String, val badge: String) {
  SEMANGAT("Bersemangat", "Energi Tinggi"),
  TENANG("Tenang", "Seimbang"),
  FOKUS("Fokus", "Konsentrasi Penuh"),
  LELAH("Lelah", "Butuh Istirahat"),
  KURANG_FOKUS("Kurang Fokus", "Perlu Evaluasi");

  companion object {
    fun fromRaw(raw: String?): MoodOption =
      entries.firstOrNull { it.name == raw } ?: FOKUS
  }
}

enum class NoteTag(val label: String) {
  REFLEKSI("Refleksi"),
  IDE("Ide"),
  SYUKUR("Syukur"),
  TARGET("Target");

  companion object {
    fun fromRaw(raw: String?): NoteTag =
      entries.firstOrNull { it.name == raw } ?: REFLEKSI
  }
}

enum class QuoteCategory(val label: String) {
  KONSISTENSI("Konsistensi"),
  FOKUS("Fokus & Waktu"),
  KETEKUNAN("Ketekunan"),
  PENGEMBANGAN("Pengembangan Diri")
}

enum class ThemeMode(val label: String) {
  SYSTEM("Ikuti Sistem"),
  LIGHT("Mode Terang"),
  DARK("Mode Gelap");

  companion object {
    fun fromRaw(raw: String?): ThemeMode =
      entries.firstOrNull { it.name == raw } ?: SYSTEM
  }
}

@Keep
@IgnoreExtraProperties
data class HabitEntity(
  @DocumentId val id: String = "",
  val userId: String = "",
  val title: String = "",
  val description: String = "",
  val timeOfDay: String = TimeOfDaySlot.PAGI.name,
  val iconKey: String = HabitIconType.CHECK.name,
  val reminderTime: String? = null,
  val targetDaysPerWeek: Long = 7L,
  val archived: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val slotEnum: TimeOfDaySlot
    get() = TimeOfDaySlot.fromRaw(timeOfDay)

  val iconEnum: HabitIconType
    get() = HabitIconType.fromRaw(iconKey)
}

@Keep
@IgnoreExtraProperties
data class HabitLogEntity(
  @DocumentId val id: String = "",
  val userId: String = "",
  val habitId: String = "",
  val dateKey: String = "",
  val completed: Boolean = true,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DailyEvaluationEntity(
  @DocumentId val id: String = "",
  val userId: String = "",
  val dateKey: String = "",
  val disciplineScore: Long = 3L,
  val mood: String = MoodOption.FOKUS.name,
  val wins: String = "",
  val obstacles: String = "",
  val tomorrowPlan: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val moodEnum: MoodOption
    get() = MoodOption.fromRaw(mood)
}

@Keep
@IgnoreExtraProperties
data class DailyNoteEntity(
  @DocumentId val id: String = "",
  val userId: String = "",
  val dateKey: String = "",
  val title: String = "",
  val content: String = "",
  val tag: String = NoteTag.REFLEKSI.name,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val tagEnum: NoteTag
    get() = NoteTag.fromRaw(tag)
}

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}
