package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.DailyEvaluationEntity
import com.example.data.model.DailyNoteEntity
import com.example.data.model.DisciplineAnalytics
import com.example.data.model.DisciplineSummary
import com.example.data.model.HabitEntity
import com.example.data.model.HabitIconType
import com.example.data.model.HabitLogEntity
import com.example.data.model.MoodOption
import com.example.data.model.MotivationalQuote
import com.example.data.model.MotivationalQuotesCatalog
import com.example.data.model.NoteTag
import com.example.data.model.QuoteCategory
import com.example.data.model.ThemeMode
import com.example.data.model.TimeOfDaySlot
import com.example.data.model.UiState
import com.example.data.prefs.ReminderSettings
import com.example.data.prefs.UserPreferencesRepository
import com.example.data.remote.DisciplineRepository
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class DashboardContent(
  val habits: List<HabitEntity>,
  val logs: List<HabitLogEntity>,
  val evaluations: List<DailyEvaluationEntity>,
  val notes: List<DailyNoteEntity>,
  val summary: DisciplineSummary,
  val todayCompletedHabitIds: Set<String>,
  val todayEvaluation: DailyEvaluationEntity?,
  val activeQuote: MotivationalQuote,
  val reminderSettings: ReminderSettings,
  val themeMode: ThemeMode,
)

class DisciplineViewModel(
  private val repository: DisciplineRepository,
  private val prefsRepository: UserPreferencesRepository,
  private val currentUserId: String,
  private val onSyncWidget: suspend (
    userId: String,
    habits: List<HabitEntity>,
    logs: List<HabitLogEntity>,
    streakDays: Int,
    quote: MotivationalQuote,
  ) -> Unit = { _, _, _, _, _ -> },
  private val onScheduleReminders: (ReminderSettings) -> Unit = {},
) : ViewModel() {

  private val _userMessage = MutableStateFlow<String?>(null)
  val userMessage: StateFlow<String?> = _userMessage.asStateFlow()

  private val _isBusy = MutableStateFlow(false)
  val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

  private val rawDataFlow = combine(
    repository.observeHabits(currentUserId),
    repository.observeHabitLogs(currentUserId),
    repository.observeEvaluations(currentUserId),
    repository.observeNotes(currentUserId),
  ) { habits, logs, evaluations, notes ->
    QuadData(habits, logs, evaluations, notes)
  }

  private val prefsCombinedFlow = combine(
    prefsRepository.themeModeFlow,
    prefsRepository.reminderSettingsFlow,
    prefsRepository.quoteOffsetFlow,
  ) { themeMode, reminderSettings, quoteOffset ->
    Triple(themeMode, reminderSettings, quoteOffset)
  }

  val uiState: StateFlow<UiState<DashboardContent>> = combine(
    rawDataFlow,
    prefsCombinedFlow,
  ) { quad, (themeMode, reminderSettings, quoteOffset) ->
    val today = LocalDate.now()
    val todayKey = today.toString()
    val sortedHabits = quad.habits.sortedWith(
      compareBy<HabitEntity> { it.slotEnum.ordinal }.thenBy { it.title.lowercase() }
    )
    val sortedEvaluations = quad.evaluations.sortedByDescending { it.dateKey }
    val sortedNotes = quad.notes.sortedWith(
      compareByDescending<DailyNoteEntity> { it.dateKey }
        .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
    )

    val summary = DisciplineAnalytics.compute(
      habits = sortedHabits,
      logs = quad.logs,
      evaluations = sortedEvaluations,
      notes = sortedNotes,
      today = today,
    )

    val todayCompletedIds = quad.logs
      .filter { it.dateKey == todayKey && it.completed }
      .map { it.habitId }
      .toSet()

    val todayEval = sortedEvaluations.firstOrNull { it.dateKey == todayKey }
    val quote = MotivationalQuotesCatalog.quoteFor(
      date = today,
      offset = quoteOffset,
      preferredCategory = reminderSettings.preferredQuoteCategory,
    )

    DashboardContent(
      habits = sortedHabits,
      logs = quad.logs,
      evaluations = sortedEvaluations,
      notes = sortedNotes,
      summary = summary,
      todayCompletedHabitIds = todayCompletedIds,
      todayEvaluation = todayEval,
      activeQuote = quote,
      reminderSettings = reminderSettings,
      themeMode = themeMode,
    )
  }
    .onEach { content ->
      viewModelScope.launch {
        onSyncWidget(
          currentUserId,
          content.habits,
          content.logs,
          content.summary.currentStreakDays,
          content.activeQuote,
        )
      }
    }
    .let { flow ->
      kotlinx.coroutines.flow.flow<UiState<DashboardContent>> {
        flow.collect { emit(UiState.Success(it)) }
      }.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        emit(UiState.Error(rootError.localizedMessage ?: "Gagal memuat data kedisiplinan"))
      }
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000L),
      initialValue = UiState.Loading,
    )

  fun clearMessage() {
    _userMessage.value = null
  }

  fun toggleHabitForToday(habitId: String, currentlyCompleted: Boolean) {
    val todayKey = LocalDate.now().toString()
    viewModelScope.launch {
      val result = repository.toggleHabitLog(
        userId = currentUserId,
        habitId = habitId,
        dateKey = todayKey,
        completed = !currentlyCompleted,
      )
      result.onFailure {
        _userMessage.value = it.localizedMessage ?: "Gagal memperbarui status kebiasaan"
      }
    }
  }

  fun saveHabit(
    editingHabitId: String?,
    title: String,
    description: String,
    timeOfDay: TimeOfDaySlot,
    iconType: HabitIconType,
    reminderTime: String?,
    targetDaysPerWeek: Int,
  ) {
    viewModelScope.launch {
      _isBusy.value = true
      val result = if (editingHabitId.isNullOrBlank()) {
        repository.createHabit(
          userId = currentUserId,
          title = title,
          description = description,
          timeOfDay = timeOfDay,
          iconType = iconType,
          reminderTime = reminderTime,
          targetDaysPerWeek = targetDaysPerWeek,
        ).map { Unit }
      } else {
        repository.updateHabit(
          userId = currentUserId,
          habitId = editingHabitId,
          title = title,
          description = description,
          timeOfDay = timeOfDay,
          iconType = iconType,
          reminderTime = reminderTime,
          targetDaysPerWeek = targetDaysPerWeek,
        )
      }
      _isBusy.value = false
      result
        .onSuccess {
          _userMessage.value = if (editingHabitId.isNullOrBlank()) {
            "Kebiasaan baru berhasil ditambahkan"
          } else {
            "Kebiasaan berhasil diperbarui"
          }
        }
        .onFailure {
          _userMessage.value = it.localizedMessage ?: "Gagal menyimpan kebiasaan"
        }
    }
  }

  fun deleteHabit(habitId: String) {
    viewModelScope.launch {
      _isBusy.value = true
      val result = repository.deleteHabit(currentUserId, habitId)
      _isBusy.value = false
      result
        .onSuccess { _userMessage.value = "Kebiasaan dihapus" }
        .onFailure { _userMessage.value = it.localizedMessage ?: "Gagal menghapus kebiasaan" }
    }
  }

  fun createStarterRoutine() {
    viewModelScope.launch {
      _isBusy.value = true
      val starters = listOf(
        StarterTemplate("Bangun Tepat Waktu & Minum Air", "Awali hari dengan hidrasi sebelum menyentuh ponsel.", TimeOfDaySlot.PAGI, HabitIconType.WATER, "05:30"),
        StarterTemplate("Olahraga Ringan 20 Menit", "Peregangan, jalan pagi, atau latihan fisik teratur.", TimeOfDaySlot.PAGI, HabitIconType.FITNESS, "06:00"),
        StarterTemplate("Blok Fokus Kerja/Belajar", "Selesaikan 1 tugas prioritas tanpa distraksi.", TimeOfDaySlot.SIANG, HabitIconType.CODE, "13:00"),
        StarterTemplate("Membaca Buku 15 Menit", "Tambah wawasan sebelum beristirahat malam.", TimeOfDaySlot.MALAM, HabitIconType.BOOK, "21:00"),
      )
      var allOk = true
      for (item in starters) {
        val res = repository.createHabit(
          userId = currentUserId,
          title = item.title,
          description = item.desc,
          timeOfDay = item.slot,
          iconType = item.icon,
          reminderTime = item.reminder,
          targetDaysPerWeek = 7,
        )
        if (res.isFailure) allOk = false
      }
      _isBusy.value = false
      _userMessage.value = if (allOk) {
        "Pola kebiasaan awal berhasil dibuat!"
      } else {
        "Sebagian kebiasaan gagal dibuat, silakan coba lagi."
      }
    }
  }

  fun saveEvaluation(
    dateKey: String,
    score: Int,
    mood: MoodOption,
    wins: String,
    obstacles: String,
    tomorrowPlan: String,
  ) {
    viewModelScope.launch {
      _isBusy.value = true
      val result = repository.upsertEvaluation(
        userId = currentUserId,
        dateKey = dateKey,
        disciplineScore = score,
        mood = mood,
        wins = wins,
        obstacles = obstacles,
        tomorrowPlan = tomorrowPlan,
      )
      _isBusy.value = false
      result
        .onSuccess { _userMessage.value = "Evaluasi harian tersimpan" }
        .onFailure { _userMessage.value = it.localizedMessage ?: "Gagal menyimpan evaluasi" }
    }
  }

  fun saveNote(
    editingNoteId: String?,
    dateKey: String,
    title: String,
    content: String,
    tag: NoteTag,
  ) {
    viewModelScope.launch {
      _isBusy.value = true
      val result = if (editingNoteId.isNullOrBlank()) {
        repository.createNote(currentUserId, dateKey, title, content, tag)
      } else {
        repository.updateNote(currentUserId, editingNoteId, dateKey, title, content, tag)
      }
      _isBusy.value = false
      result
        .onSuccess { _userMessage.value = "Catatan harian tersimpan" }
        .onFailure { _userMessage.value = it.localizedMessage ?: "Gagal menyimpan catatan" }
    }
  }

  fun deleteNote(noteId: String) {
    viewModelScope.launch {
      repository.deleteNote(currentUserId, noteId)
        .onSuccess { _userMessage.value = "Catatan dihapus" }
        .onFailure { _userMessage.value = it.localizedMessage ?: "Gagal menghapus catatan" }
    }
  }

  fun cycleQuote() {
    viewModelScope.launch {
      prefsRepository.incrementQuoteOffset()
    }
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch {
      prefsRepository.setThemeMode(mode)
    }
  }

  fun updateMorningReminder(enabled: Boolean, hour: Int, minute: Int) {
    viewModelScope.launch {
      prefsRepository.updateMorningReminder(enabled, hour, minute)
      onScheduleReminders(prefsRepository.getCurrentReminderSettings())
    }
  }

  fun updateEveningReminder(enabled: Boolean, hour: Int, minute: Int) {
    viewModelScope.launch {
      prefsRepository.updateEveningEvalReminder(enabled, hour, minute)
      onScheduleReminders(prefsRepository.getCurrentReminderSettings())
    }
  }

  fun setPreferredQuoteCategory(category: QuoteCategory?) {
    viewModelScope.launch {
      prefsRepository.setPreferredQuoteCategory(category)
    }
  }

  private data class QuadData(
    val habits: List<HabitEntity>,
    val logs: List<HabitLogEntity>,
    val evaluations: List<DailyEvaluationEntity>,
    val notes: List<DailyNoteEntity>,
  )

  private data class StarterTemplate(
    val title: String,
    val desc: String,
    val slot: TimeOfDaySlot,
    val icon: HabitIconType,
    val reminder: String,
  )
}
