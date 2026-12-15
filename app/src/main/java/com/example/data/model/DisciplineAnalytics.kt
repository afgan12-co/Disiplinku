package com.example.data.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

data class DailyStatPoint(
  val dateKey: String,
  val dayLabel: String,
  val completedCount: Int,
  val totalCount: Int,
  val rate: Float,
)

data class HabitPerformance(
  val habit: HabitEntity,
  val completedLast14Days: Int,
  val rateLast14Days: Float,
  val currentStreak: Int,
  val bestStreak: Int,
)

data class DisciplineSummary(
  val todayDateKey: String,
  val todayCompleted: Int,
  val todayTotal: Int,
  val todayRate: Float,
  val currentStreakDays: Int,
  val bestStreakDays: Int,
  val weeklyAverageRate: Float,
  val last7Days: List<DailyStatPoint>,
  val last28Days: List<DailyStatPoint>,
  val habitPerformances: List<HabitPerformance>,
  val averageEvaluationScore: Float,
  val totalNotesCount: Int,
  val totalEvaluationsCount: Int,
)

object DisciplineAnalytics {
  private val idLocale = Locale.forLanguageTag("id-ID")

  fun compute(
    habits: List<HabitEntity>,
    logs: List<HabitLogEntity>,
    evaluations: List<DailyEvaluationEntity>,
    notes: List<DailyNoteEntity>,
    today: LocalDate = LocalDate.now(),
  ): DisciplineSummary {
    val activeHabits = habits.filter { !it.archived }
    val activeIds = activeHabits.map { it.id }.toSet()
    val completedByDate: Map<String, Set<String>> = logs
      .filter { it.completed && it.habitId in activeIds }
      .groupBy { it.dateKey }
      .mapValues { (_, list) -> list.map { it.habitId }.toSet() }

    val totalHabits = activeHabits.size
    val todayKey = today.toString()
    val todayCompletedIds = completedByDate[todayKey].orEmpty()
    val todayCompleted = todayCompletedIds.size
    val todayRate = if (totalHabits > 0) todayCompleted.toFloat() / totalHabits else 0f

    val last7Days = (6 downTo 0).map { offset ->
      val date = today.minusDays(offset.toLong())
      val key = date.toString()
      val count = completedByDate[key]?.size ?: 0
      val rate = if (totalHabits > 0) (count.toFloat() / totalHabits).coerceIn(0f, 1f) else 0f
      DailyStatPoint(
        dateKey = key,
        dayLabel = shortIndonesianDay(date.dayOfWeek),
        completedCount = count,
        totalCount = totalHabits,
        rate = rate,
      )
    }

    val last28Days = (27 downTo 0).map { offset ->
      val date = today.minusDays(offset.toLong())
      val key = date.toString()
      val count = completedByDate[key]?.size ?: 0
      val rate = if (totalHabits > 0) (count.toFloat() / totalHabits).coerceIn(0f, 1f) else 0f
      DailyStatPoint(
        dateKey = key,
        dayLabel = date.dayOfMonth.toString(),
        completedCount = count,
        totalCount = totalHabits,
        rate = rate,
      )
    }

    // Overall daily discipline streak: a day counts as disciplined if >= 1 habit done (and >= 50% when >1 habit)
    fun isDayDisciplined(dateKey: String): Boolean {
      if (totalHabits == 0) return false
      val count = completedByDate[dateKey]?.size ?: 0
      return count > 0 && (count.toFloat() / totalHabits) >= 0.5f
    }

    var currentStreak = 0
    var cursor = if (isDayDisciplined(todayKey)) today else today.minusDays(1)
    while (currentStreak < 365 && isDayDisciplined(cursor.toString())) {
      currentStreak++
      cursor = cursor.minusDays(1)
    }

    // Best overall streak across last 90 days
    var bestStreak = 0
    var running = 0
    for (offset in 89 downTo 0) {
      val key = today.minusDays(offset.toLong()).toString()
      if (isDayDisciplined(key)) {
        running++
        if (running > bestStreak) bestStreak = running
      } else {
        running = 0
      }
    }

    val habitPerformances = activeHabits.map { habit ->
      val habitDates = logs
        .filter { it.habitId == habit.id && it.completed }
        .map { it.dateKey }
        .toSet()

      val completed14 = (0..13).count { offset ->
        today.minusDays(offset.toLong()).toString() in habitDates
      }
      var hStreak = 0
      var hCursor = if (todayKey in habitDates) today else today.minusDays(1)
      while (hStreak < 365 && hCursor.toString() in habitDates) {
        hStreak++
        hCursor = hCursor.minusDays(1)
      }
      var hBest = 0
      var hRun = 0
      for (offset in 89 downTo 0) {
        if (today.minusDays(offset.toLong()).toString() in habitDates) {
          hRun++
          if (hRun > hBest) hBest = hRun
        } else {
          hRun = 0
        }
      }
      HabitPerformance(
        habit = habit,
        completedLast14Days = completed14,
        rateLast14Days = (completed14 / 14f).coerceIn(0f, 1f),
        currentStreak = hStreak,
        bestStreak = hBest,
      )
    }.sortedByDescending { it.rateLast14Days }

    val weeklyAvg = if (last7Days.isNotEmpty()) {
      last7Days.map { it.rate }.average().toFloat()
    } else 0f

    val avgScore = if (evaluations.isNotEmpty()) {
      evaluations.map { it.disciplineScore.toFloat() }.average().toFloat()
    } else 0f

    return DisciplineSummary(
      todayDateKey = todayKey,
      todayCompleted = todayCompleted,
      todayTotal = totalHabits,
      todayRate = todayRate,
      currentStreakDays = currentStreak,
      bestStreakDays = bestStreak,
      weeklyAverageRate = weeklyAvg,
      last7Days = last7Days,
      last28Days = last28Days,
      habitPerformances = habitPerformances,
      averageEvaluationScore = avgScore,
      totalNotesCount = notes.size,
      totalEvaluationsCount = evaluations.size,
    )
  }

  private fun shortIndonesianDay(dayOfWeek: DayOfWeek): String = when (dayOfWeek) {
    DayOfWeek.MONDAY -> "Sen"
    DayOfWeek.TUESDAY -> "Sel"
    DayOfWeek.WEDNESDAY -> "Rab"
    DayOfWeek.THURSDAY -> "Kam"
    DayOfWeek.FRIDAY -> "Jum"
    DayOfWeek.SATURDAY -> "Sab"
    DayOfWeek.SUNDAY -> "Min"
  }

  fun formatIndonesianDate(dateKey: String): String {
    return try {
      val date = LocalDate.parse(dateKey)
      val dayName = date.dayOfWeek.getDisplayName(TextStyle.FULL, idLocale)
      val monthName = date.month.getDisplayName(TextStyle.SHORT, idLocale)
      "${dayName.replaceFirstChar { it.uppercase() }}, ${date.dayOfMonth} $monthName ${date.year}"
    } catch (_: Exception) {
      dateKey
    }
  }
}
