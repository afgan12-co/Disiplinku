package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DailyEvaluationEntity
import com.example.data.model.DailyNoteEntity
import com.example.data.model.DisciplineAnalytics
import com.example.data.model.MoodOption
import com.example.data.model.NoteTag
import com.example.ui.DashboardContent
import java.time.LocalDate

enum class JournalSection {
  EVALUATION,
  NOTES,
}

@Composable
fun JournalScreen(
  content: DashboardContent,
  selectedSection: JournalSection,
  onSelectSection: (JournalSection) -> Unit,
  onSaveEvaluation: (
    dateKey: String,
    score: Int,
    mood: MoodOption,
    wins: String,
    obstacles: String,
    tomorrowPlan: String,
  ) -> Unit,
  onSaveNote: (
    editingNoteId: String?,
    dateKey: String,
    title: String,
    content: String,
    tag: NoteTag,
  ) -> Unit,
  onDeleteNote: (String) -> Unit,
) {
  var editingNote by remember { mutableStateOf<DailyNoteEntity?>(null) }
  var showNoteDialog by remember { mutableStateOf(false) }

  Column(modifier = Modifier.fillMaxSize()) {
    SingleChoiceSegmentedButtonRow(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
      SegmentedButton(
        selected = selectedSection == JournalSection.EVALUATION,
        onClick = { onSelectSection(JournalSection.EVALUATION) },
        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
        icon = {
          Icon(
            Icons.Filled.RateReview,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
        },
        modifier = Modifier.testTag("tab_evaluation"),
      ) {
        Text(stringResource(R.string.daily_evaluation))
      }
      SegmentedButton(
        selected = selectedSection == JournalSection.NOTES,
        onClick = { onSelectSection(JournalSection.NOTES) },
        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
        icon = {
          Icon(
            Icons.Filled.EditNote,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
        },
        modifier = Modifier.testTag("tab_notes"),
      ) {
        Text(stringResource(R.string.daily_notes))
      }
    }

    when (selectedSection) {
      JournalSection.EVALUATION -> EvaluationSectionView(
        todayDateKey = content.summary.todayDateKey,
        todayEvaluation = content.todayEvaluation,
        history = content.evaluations,
        onSaveEvaluation = onSaveEvaluation,
      )

      JournalSection.NOTES -> NotesSectionView(
        notes = content.notes,
        onAddNoteClick = {
          editingNote = null
          showNoteDialog = true
        },
        onEditNoteClick = { note ->
          editingNote = note
          showNoteDialog = true
        },
        onDeleteNote = onDeleteNote,
      )
    }
  }

  if (showNoteDialog) {
    NoteEditorDialog(
      initialNote = editingNote,
      defaultDateKey = content.summary.todayDateKey,
      onDismiss = { showNoteDialog = false },
      onSave = { title, body, tag, dateKey ->
        onSaveNote(editingNote?.id, dateKey, title, body, tag)
        showNoteDialog = false
      },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EvaluationSectionView(
  todayDateKey: String,
  todayEvaluation: DailyEvaluationEntity?,
  history: List<DailyEvaluationEntity>,
  onSaveEvaluation: (String, Int, MoodOption, String, String, String) -> Unit,
) {
  var score by remember(todayEvaluation) {
    mutableIntStateOf((todayEvaluation?.disciplineScore ?: 4L).toInt().coerceIn(1, 5))
  }
  var mood by remember(todayEvaluation) {
    mutableStateOf(todayEvaluation?.moodEnum ?: MoodOption.FOKUS)
  }
  var wins by remember(todayEvaluation) { mutableStateOf(todayEvaluation?.wins ?: "") }
  var obstacles by remember(todayEvaluation) { mutableStateOf(todayEvaluation?.obstacles ?: "") }
  var tomorrowPlan by remember(todayEvaluation) {
    mutableStateOf(todayEvaluation?.tomorrowPlan ?: "")
  }

  LaunchedEffect(todayEvaluation?.id, todayEvaluation?.updatedAt) {
    if (todayEvaluation != null) {
      score = todayEvaluation.disciplineScore.toInt().coerceIn(1, 5)
      mood = todayEvaluation.moodEnum
      wins = todayEvaluation.wins
      obstacles = todayEvaluation.obstacles
      tomorrowPlan = todayEvaluation.tomorrowPlan
    }
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      ) {
        Column(
          modifier = Modifier.padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Column {
            Text(
              text = "Evaluasi ${DisciplineAnalytics.formatIndonesianDate(todayDateKey)}",
              style = MaterialTheme.typography.titleLarge,
            )
            Text(
              text = "Ukur kualitas kedisiplinan Anda hari ini secara jujur.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = "Skor Kedisiplinan ($score / 5)",
              style = MaterialTheme.typography.labelLarge,
            )
            Row(
              horizontalArrangement = Arrangement.spacedBy(4.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              (1..5).forEach { value ->
                IconButton(
                  onClick = { score = value },
                  modifier = Modifier.testTag("eval_score_$value"),
                ) {
                  Icon(
                    imageVector = if (value <= score) Icons.Filled.Star else Icons.Outlined.StarOutline,
                    contentDescription = "Skor $value",
                    tint = if (value <= score) {
                      MaterialTheme.colorScheme.secondary
                    } else {
                      MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(32.dp),
                  )
                }
              }
            }
            Text(
              text = when (score) {
                5 -> "Sangat Disiplin — Konsisten penuh dan penuh kendali."
                4 -> "Baik — Sebagian besar rutinitas berjalan lancar."
                3 -> "Cukup — Terjaga namun masih ada ruang perbaikan."
                2 -> "Perlu Fokus Ulang — Banyak gangguan hari ini."
                else -> "Mulai Ulang Besok — Evaluasi dan sederhanakan target."
              },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }

          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = "Kondisi Energi & Fokus",
              style = MaterialTheme.typography.labelLarge,
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              MoodOption.entries.forEach { option ->
                FilterChip(
                  selected = mood == option,
                  onClick = { mood = option },
                  label = { Text(option.label) },
                )
              }
            }
          }

          OutlinedTextField(
            value = wins,
            onValueChange = { if (it.length <= 500) wins = it },
            label = { Text("Pencapaian Utama Hari Ini") },
            placeholder = { Text("Hal baik apa yang berhasil Anda tuntaskan?") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("eval_wins_input"),
          )

          OutlinedTextField(
            value = obstacles,
            onValueChange = { if (it.length <= 500) obstacles = it },
            label = { Text("Hambatan & Distraksi") },
            placeholder = { Text("Apa yang menghambat fokus Anda hari ini?") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("eval_obstacles_input"),
          )

          OutlinedTextField(
            value = tomorrowPlan,
            onValueChange = { if (it.length <= 500) tomorrowPlan = it },
            label = { Text("Rencana Perbaikan Besok") },
            placeholder = { Text("Satu penyesuaian konkret untuk hari esok") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("eval_plan_input"),
          )

          Button(
            onClick = {
              onSaveEvaluation(todayDateKey, score, mood, wins, obstacles, tomorrowPlan)
            },
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("save_evaluation_button"),
          ) {
            Text(if (todayEvaluation == null) "Simpan Evaluasi Hari Ini" else "Perbarui Evaluasi")
          }
        }
      }
    }

    if (history.isNotEmpty()) {
      item {
        Text(
          text = "Riwayat Evaluasi (${history.size})",
          style = MaterialTheme.typography.titleMedium,
          modifier = Modifier.padding(top = 4.dp),
        )
      }
      items(history, key = { it.id.ifBlank { it.dateKey } }) { eval ->
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = DisciplineAnalytics.formatIndonesianDate(eval.dateKey),
                style = MaterialTheme.typography.titleSmall,
              )
              Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(50),
              ) {
                Text(
                  text = "${eval.disciplineScore}/5 • ${eval.moodEnum.label}",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
            }
            if (eval.wins.isNotBlank()) {
              Text(
                text = "Pencapaian: ${eval.wins}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
            if (eval.obstacles.isNotBlank()) {
              Text(
                text = "Hambatan: ${eval.obstacles}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            if (eval.tomorrowPlan.isNotBlank()) {
              Text(
                text = "Rencana Esok: ${eval.tomorrowPlan}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NotesSectionView(
  notes: List<DailyNoteEntity>,
  onAddNoteClick: () -> Unit,
  onEditNoteClick: (DailyNoteEntity) -> Unit,
  onDeleteNote: (String) -> Unit,
) {
  var searchQuery by remember { mutableStateOf("") }
  var selectedTag by remember { mutableStateOf<NoteTag?>(null) }

  val filteredNotes = remember(notes, searchQuery, selectedTag) {
    notes.filter { note ->
      val matchesTag = selectedTag == null || note.tagEnum == selectedTag
      val q = searchQuery.trim().lowercase()
      val matchesQuery = q.isEmpty() ||
        note.title.lowercase().contains(q) ||
        note.content.lowercase().contains(q)
      matchesTag && matchesQuery
    }
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
          onClick = onAddNoteClick,
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("add_note_button"),
        ) {
          Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("Tulis Catatan Harian Baru")
        }

        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          placeholder = { Text("Cari catatan harian...") },
          leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          FilterChip(
            selected = selectedTag == null,
            onClick = { selectedTag = null },
            label = { Text("Semua") },
          )
          NoteTag.entries.forEach { tag ->
            FilterChip(
              selected = selectedTag == tag,
              onClick = { selectedTag = if (selectedTag == tag) null else tag },
              label = { Text(tag.label) },
            )
          }
        }
      }
    }

    if (filteredNotes.isEmpty()) {
      item {
        Card(
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(24.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = if (notes.isEmpty()) {
                "Belum ada catatan harian. Catat pikiran, ide, atau hal yang Anda syukuri hari ini."
              } else {
                "Tidak ada catatan yang sesuai pencarian."
              },
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    } else {
      items(filteredNotes, key = { it.id }) { note ->
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          modifier = Modifier
            .fillMaxWidth()
            .clickable { onEditNoteClick(note) }
            .testTag("note_card_${note.id}"),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(50),
              ) {
                Text(
                  text = note.tagEnum.label,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
              Text(
                text = DisciplineAnalytics.formatIndonesianDate(note.dateKey),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Text(
              text = note.title,
              style = MaterialTheme.typography.titleMedium,
            )
            Text(
              text = note.content,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 4,
              overflow = TextOverflow.Ellipsis,
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.End,
            ) {
              IconButton(onClick = { onEditNoteClick(note) }) {
                Icon(
                  imageVector = Icons.Filled.Edit,
                  contentDescription = "Ubah catatan",
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
              IconButton(onClick = { onDeleteNote(note.id) }) {
                Icon(
                  imageVector = Icons.Filled.DeleteOutline,
                  contentDescription = "Hapus catatan",
                  tint = MaterialTheme.colorScheme.error,
                )
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NoteEditorDialog(
  initialNote: DailyNoteEntity?,
  defaultDateKey: String,
  onDismiss: () -> Unit,
  onSave: (title: String, body: String, tag: NoteTag, dateKey: String) -> Unit,
) {
  var title by remember(initialNote) { mutableStateOf(initialNote?.title ?: "") }
  var content by remember(initialNote) { mutableStateOf(initialNote?.content ?: "") }
  var selectedTag by remember(initialNote) {
    mutableStateOf(initialNote?.tagEnum ?: NoteTag.REFLEKSI)
  }
  val dateKey = initialNote?.dateKey?.ifBlank { defaultDateKey } ?: LocalDate.now().toString()
  var hasError by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = if (initialNote == null) "Catatan Harian Baru" else "Ubah Catatan",
        style = MaterialTheme.typography.titleLarge,
      )
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedTextField(
          value = title,
          onValueChange = {
            if (it.length <= 100) {
              title = it
              hasError = false
            }
          },
          label = { Text("Judul Catatan") },
          singleLine = true,
          isError = hasError && title.isBlank(),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("note_title_input"),
        )

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          NoteTag.entries.forEach { tag ->
            FilterChip(
              selected = selectedTag == tag,
              onClick = { selectedTag = tag },
              label = { Text(tag.label) },
            )
          }
        }

        OutlinedTextField(
          value = content,
          onValueChange = {
            if (it.length <= 2000) {
              content = it
              hasError = false
            }
          },
          label = { Text("Isi Catatan") },
          placeholder = { Text("Tuliskan refleksi, pembelajaran, atau ide hari ini...") },
          minLines = 4,
          maxLines = 8,
          isError = hasError && content.isBlank(),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("note_content_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (title.isBlank() || content.isBlank()) {
            hasError = true
            return@Button
          }
          onSave(title, content, selectedTag, dateKey)
        },
        modifier = Modifier.testTag("save_note_button"),
      ) {
        Text("Simpan")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Batal")
      }
    },
  )
}
