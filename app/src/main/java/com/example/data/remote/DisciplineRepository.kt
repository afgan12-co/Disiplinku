package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.DailyEvaluationEntity
import com.example.data.model.DailyNoteEntity
import com.example.data.model.HabitEntity
import com.example.data.model.HabitIconType
import com.example.data.model.HabitLogEntity
import com.example.data.model.MoodOption
import com.example.data.model.NoteTag
import com.example.data.model.TimeOfDaySlot
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class DisciplineRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(expectedUserId: String): String {
    val uid = auth.currentUser?.uid
      ?: throw IllegalStateException("Silakan masuk dengan Google terlebih dahulu.")
    check(uid == expectedUserId) { "Sesi pengguna berubah; operasi dibatalkan." }
    return uid
  }

  private fun userDoc(userId: String) = db.collection("users").document(userId)

  fun observeHabits(userId: String): Flow<List<HabitEntity>> = flow {
    requireUserId(userId)
    val path = "users/$userId/habits"
    emitAll(
      userDoc(userId).collection("habits")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            HabitEntity::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
          ).filter { !it.archived }
        }
        .catch { error ->
          handleFlowError(error, OperationType.LIST, path, userId)
          throw error
        }
    )
  }

  fun observeHabitLogs(userId: String): Flow<List<HabitLogEntity>> = flow {
    requireUserId(userId)
    val path = "users/$userId/habitLogs"
    emitAll(
      userDoc(userId).collection("habitLogs")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            HabitLogEntity::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
          )
        }
        .catch { error ->
          handleFlowError(error, OperationType.LIST, path, userId)
          throw error
        }
    )
  }

  fun observeEvaluations(userId: String): Flow<List<DailyEvaluationEntity>> = flow {
    requireUserId(userId)
    val path = "users/$userId/evaluations"
    emitAll(
      userDoc(userId).collection("evaluations")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            DailyEvaluationEntity::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
          )
        }
        .catch { error ->
          handleFlowError(error, OperationType.LIST, path, userId)
          throw error
        }
    )
  }

  fun observeNotes(userId: String): Flow<List<DailyNoteEntity>> = flow {
    requireUserId(userId)
    val path = "users/$userId/notes"
    emitAll(
      userDoc(userId).collection("notes")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            DailyNoteEntity::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
          )
        }
        .catch { error ->
          handleFlowError(error, OperationType.LIST, path, userId)
          throw error
        }
    )
  }

  private fun handleFlowError(
    error: Throwable,
    operationType: OperationType,
    path: String,
    expectedUid: String,
  ) {
    val firestoreError = generateSequence(error) { it.cause }
      .filterIsInstance<FirebaseFirestoreException>()
      .firstOrNull()
    if (firestoreError == null && error is CancellationException) throw error
    val exceptionToLog = firestoreError ?: (error as? Exception)
    if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
      handleFirestoreError(exceptionToLog, operationType, path)
    }
  }

  suspend fun createHabit(
    userId: String,
    title: String,
    description: String,
    timeOfDay: TimeOfDaySlot,
    iconType: HabitIconType,
    reminderTime: String?,
    targetDaysPerWeek: Int,
  ): Result<String> {
    var docPath = "users/$userId/habits"
    return try {
      val uid = requireUserId(userId)
      val cleanTitle = title.trim()
      require(cleanTitle.length in 1..80) { "Judul kebiasaan harus 1–80 karakter." }
      val cleanDesc = description.trim().take(200)
      val cleanTarget = targetDaysPerWeek.coerceIn(1, 7).toLong()
      val validReminder = reminderTime?.trim()?.takeIf {
        Regex("^([01][0-9]|2[0-3]):[0-5][0-9]$").matches(it)
      }

      val docRef = userDoc(uid).collection("habits").document()
      docPath = docRef.path
      val payload = buildMap<String, Any> {
        put("userId", uid)
        put("title", cleanTitle)
        put("description", cleanDesc)
        put("timeOfDay", timeOfDay.name)
        put("iconKey", iconType.name)
        if (validReminder != null) put("reminderTime", validReminder)
        put("targetDaysPerWeek", cleanTarget)
        put("archived", false)
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
      }
      docRef.set(payload).await()
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateHabit(
    userId: String,
    habitId: String,
    title: String,
    description: String,
    timeOfDay: TimeOfDaySlot,
    iconType: HabitIconType,
    reminderTime: String?,
    targetDaysPerWeek: Int,
  ): Result<Unit> {
    var docPath = "users/$userId/habits/$habitId"
    return try {
      val uid = requireUserId(userId)
      require(habitId.isNotBlank()) { "ID kebiasaan tidak valid." }
      val cleanTitle = title.trim()
      require(cleanTitle.length in 1..80) { "Judul kebiasaan harus 1–80 karakter." }
      val cleanDesc = description.trim().take(200)
      val cleanTarget = targetDaysPerWeek.coerceIn(1, 7).toLong()
      val validReminder = reminderTime?.trim()?.takeIf {
        Regex("^([01][0-9]|2[0-3]):[0-5][0-9]$").matches(it)
      }

      val docRef = userDoc(uid).collection("habits").document(habitId)
      docPath = docRef.path
      val updates = mutableMapOf<String, Any>(
        "title" to cleanTitle,
        "description" to cleanDesc,
        "timeOfDay" to timeOfDay.name,
        "iconKey" to iconType.name,
        "targetDaysPerWeek" to cleanTarget,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      updates["reminderTime"] = validReminder ?: FieldValue.delete()
      docRef.update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteHabit(userId: String, habitId: String): Result<Unit> {
    var docPath = "users/$userId/habits/$habitId"
    return try {
      val uid = requireUserId(userId)
      require(habitId.isNotBlank()) { "ID kebiasaan tidak valid." }
      val docRef = userDoc(uid).collection("habits").document(habitId)
      docPath = docRef.path
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun toggleHabitLog(
    userId: String,
    habitId: String,
    dateKey: String,
    completed: Boolean,
  ): Result<Unit> {
    val logId = "${habitId}_${dateKey.replace("-", "")}"
    var docPath = "users/$userId/habitLogs/$logId"
    return try {
      val uid = requireUserId(userId)
      require(habitId.isNotBlank()) { "ID kebiasaan tidak valid." }
      require(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$").matches(dateKey)) { "Format tanggal tidak valid." }

      val docRef = userDoc(uid).collection("habitLogs").document(logId)
      docPath = docRef.path
      val existingSnapshot = docRef.get().await()
      if (existingSnapshot.exists()) {
        docRef.update(
          mapOf(
            "completed" to completed,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      } else {
        docRef.set(
          mapOf(
            "userId" to uid,
            "habitId" to habitId,
            "dateKey" to dateKey,
            "completed" to completed,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun upsertEvaluation(
    userId: String,
    dateKey: String,
    disciplineScore: Int,
    mood: MoodOption,
    wins: String,
    obstacles: String,
    tomorrowPlan: String,
  ): Result<Unit> {
    var docPath = "users/$userId/evaluations/$dateKey"
    return try {
      val uid = requireUserId(userId)
      require(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$").matches(dateKey)) { "Format tanggal tidak valid." }
      val cleanScore = disciplineScore.coerceIn(1, 5).toLong()
      val cleanWins = wins.trim().take(500)
      val cleanObstacles = obstacles.trim().take(500)
      val cleanPlan = tomorrowPlan.trim().take(500)

      val docRef = userDoc(uid).collection("evaluations").document(dateKey)
      docPath = docRef.path
      val existingSnapshot = docRef.get().await()
      if (existingSnapshot.exists()) {
        docRef.update(
          mapOf(
            "disciplineScore" to cleanScore,
            "mood" to mood.name,
            "wins" to cleanWins,
            "obstacles" to cleanObstacles,
            "tomorrowPlan" to cleanPlan,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      } else {
        docRef.set(
          mapOf(
            "userId" to uid,
            "dateKey" to dateKey,
            "disciplineScore" to cleanScore,
            "mood" to mood.name,
            "wins" to cleanWins,
            "obstacles" to cleanObstacles,
            "tomorrowPlan" to cleanPlan,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun createNote(
    userId: String,
    dateKey: String,
    title: String,
    content: String,
    tag: NoteTag,
  ): Result<Unit> {
    var docPath = "users/$userId/notes"
    return try {
      val uid = requireUserId(userId)
      val cleanTitle = title.trim()
      val cleanContent = content.trim()
      require(cleanTitle.length in 1..100) { "Judul catatan harus 1–100 karakter." }
      require(cleanContent.length in 1..2000) { "Isi catatan harus 1–2000 karakter." }
      require(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$").matches(dateKey)) { "Format tanggal tidak valid." }

      val docRef = userDoc(uid).collection("notes").document()
      docPath = docRef.path
      docRef.set(
        mapOf(
          "userId" to uid,
          "dateKey" to dateKey,
          "title" to cleanTitle,
          "content" to cleanContent,
          "tag" to tag.name,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateNote(
    userId: String,
    noteId: String,
    dateKey: String,
    title: String,
    content: String,
    tag: NoteTag,
  ): Result<Unit> {
    var docPath = "users/$userId/notes/$noteId"
    return try {
      val uid = requireUserId(userId)
      require(noteId.isNotBlank()) { "ID catatan tidak valid." }
      val cleanTitle = title.trim()
      val cleanContent = content.trim()
      require(cleanTitle.length in 1..100) { "Judul catatan harus 1–100 karakter." }
      require(cleanContent.length in 1..2000) { "Isi catatan harus 1–2000 karakter." }

      val docRef = userDoc(uid).collection("notes").document(noteId)
      docPath = docRef.path
      docRef.update(
        mapOf(
          "dateKey" to dateKey,
          "title" to cleanTitle,
          "content" to cleanContent,
          "tag" to tag.name,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteNote(userId: String, noteId: String): Result<Unit> {
    var docPath = "users/$userId/notes/$noteId"
    return try {
      val uid = requireUserId(userId)
      require(noteId.isNotBlank()) { "ID catatan tidak valid." }
      val docRef = userDoc(uid).collection("notes").document(noteId)
      docPath = docRef.path
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }
}
