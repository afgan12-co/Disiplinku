package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DisciplineAnalytics
import com.example.data.model.HabitEntity
import com.example.data.model.TimeOfDaySlot
import com.example.ui.DashboardContent
import kotlin.math.roundToInt

@Composable
fun TodayScreen(
  content: DashboardContent,
  onToggleHabit: (String, Boolean) -> Unit,
  onAddHabitClick: () -> Unit,
  onEditHabitClick: (HabitEntity) -> Unit,
  onCreateStarterRoutine: () -> Unit,
  onCycleQuote: () -> Unit,
  onNavigateToEvaluation: () -> Unit,
) {
  val summary = content.summary
  val grouped = content.habits.groupBy { it.slotEnum }
  val animatedProgress by animateFloatAsState(
    targetValue = summary.todayRate.coerceIn(0f, 1f),
    animationSpec = spring(),
    label = "today_progress",
  )

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // 1. Hero Daily Progress + Streak Card
    item {
      Card(
        colors = CardDefaults.cardColors(
          containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
        ),
        shape = RoundedCornerShape(24.dp),
      ) {
        Column(
          modifier = Modifier.padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = DisciplineAnalytics.formatIndonesianDate(summary.todayDateKey),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
              )
              Spacer(Modifier.height(2.dp))
              Text(
                text = "${summary.todayCompleted} dari ${summary.todayTotal} Kebiasaan",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
            }

            Surface(
              color = MaterialTheme.colorScheme.secondaryContainer,
              shape = RoundedCornerShape(50),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Filled.LocalFireDepartment,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSecondaryContainer,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                  text = "${summary.currentStreakDays} hari",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
              }
            }
          }

          LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
              .fillMaxWidth()
              .height(10.dp)
              .clip(RoundedCornerShape(50)),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
            strokeCap = StrokeCap.Round,
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            val pct = (summary.todayRate * 100).roundToInt()
            Text(
              text = when {
                summary.todayTotal == 0 -> "Tambahkan kebiasaan untuk memulai pola harian."
                pct == 100 -> "Luar biasa! Seluruh kebiasaan hari ini tuntas."
                pct >= 50 -> "Ritme yang solid! Pertahankan konsistensi Anda."
                else -> "Mulai dari satu langkah kecil sekarang."
              },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f),
              modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Text(
              text = "$pct%",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }
    }

    // 2. Inspiring Daily Motivation Card
    item {
      Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
      ) {
        Box(modifier = Modifier.fillMaxWidth()) {
          Image(
            painter = painterResource(id = R.drawable.img_discipline_hero),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.14f,
            modifier = Modifier.matchParentSize(),
          )
          Box(
            modifier = Modifier
              .matchParentSize()
              .background(
                Brush.horizontalGradient(
                  listOf(
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                  )
                )
              )
          )
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Filled.AutoAwesome,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.secondary,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                  text = "${stringResource(R.string.daily_motivation)} • ${content.activeQuote.category.label}",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.secondary,
                )
              }
              IconButton(
                onClick = onCycleQuote,
                modifier = Modifier.testTag("cycle_quote_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Refresh,
                  contentDescription = stringResource(R.string.cd_refresh_quote),
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
            }
            Text(
              text = "\"${content.activeQuote.text}\"",
              style = MaterialTheme.typography.bodyLarge,
              fontStyle = FontStyle.Italic,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "— ${content.activeQuote.author}",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    // 3. Quick Daily Evaluation Prompt if not evaluated today
    if (content.todayEvaluation == null) {
      item {
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
          ),
          modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onNavigateToEvaluation)
            .testTag("prompt_daily_evaluation"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Filled.RateReview,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onTertiaryContainer,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Evaluasi Harian Belum Diisi",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
              )
              Text(
                text = "Catat skor kedisiplinan, suasana hati, & rencana esok.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f),
              )
            }
            TextButton(onClick = onNavigateToEvaluation) {
              Text("Isi")
            }
          }
        }
      }
    }

    // 4. Empty State OR Time-of-Day Routine Groups
    if (content.habits.isEmpty()) {
      item {
        Card(
          shape = RoundedCornerShape(24.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Image(
              painter = painterResource(id = R.drawable.img_empty_habits),
              contentDescription = stringResource(R.string.cd_empty_illustration),
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .clip(RoundedCornerShape(16.dp)),
            )
            Text(
              text = "Susun Pola Kebiasaan Pertama Anda",
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "Kebiasaan yang jelas dari pagi hingga malam membantu Anda menjaga fokus tanpa ragu.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
              onClick = onCreateStarterRoutine,
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("starter_routine_button"),
            ) {
              Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text("Gunakan Pola Awal (4 Kebiasaan)")
            }
            OutlinedButton(
              onClick = onAddHabitClick,
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("empty_add_habit_button"),
            ) {
              Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text("Buat Kebiasaan Sendiri")
            }
          }
        }
      }
    } else {
      TimeOfDaySlot.entries.forEach { slot ->
        val slotHabits = grouped[slot].orEmpty()
        if (slotHabits.isNotEmpty()) {
          item(key = "header_${slot.name}") {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = slot.toVector(),
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                  text = "Rutinitas ${slot.label}",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onBackground,
                )
              }
              Text(
                text = slot.subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          items(slotHabits, key = { it.id }) { habit ->
            val isCompleted = habit.id in content.todayCompletedHabitIds
            val perf = summary.habitPerformances.firstOrNull { it.habit.id == habit.id }
            HabitItemCard(
              habit = habit,
              completed = isCompleted,
              streakDays = perf?.currentStreak ?: 0,
              onToggle = { onToggleHabit(habit.id, isCompleted) },
              onEdit = { onEditHabitClick(habit) },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun HabitItemCard(
  habit: HabitEntity,
  completed: Boolean,
  streakDays: Int,
  onToggle: () -> Unit,
  onEdit: () -> Unit,
) {
  val haptic = LocalHapticFeedback.current
  val containerColor by animateColorAsState(
    targetValue = if (completed) {
      MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f)
    } else {
      MaterialTheme.colorScheme.surface
    },
    label = "habit_card_bg",
  )

  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = containerColor),
    elevation = CardDefaults.cardElevation(defaultElevation = if (completed) 0.dp else 1.dp),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("habit_card_${habit.id}"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clickable {
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          onToggle()
        }
        .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      // 48dp touch-target check circle
      Box(
        modifier = Modifier
          .size(48.dp)
          .clip(CircleShape)
          .clickable {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onToggle()
          }
          .testTag("habit_toggle_${habit.id}"),
        contentAlignment = Alignment.Center,
      ) {
        Surface(
          shape = CircleShape,
          color = if (completed) {
            MaterialTheme.colorScheme.primary
          } else {
            MaterialTheme.colorScheme.surfaceVariant
          },
          modifier = Modifier.size(30.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            if (completed) {
              Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = stringResource(R.string.cd_habit_check),
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(18.dp),
              )
            } else {
              Icon(
                imageVector = habit.iconEnum.toVector(),
                contentDescription = habit.iconEnum.label,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
              )
            }
          }
        }
      }

      Spacer(Modifier.width(8.dp))

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        Text(
          text = habit.title,
          style = MaterialTheme.typography.titleMedium,
          color = if (completed) {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
          } else {
            MaterialTheme.colorScheme.onSurface
          },
          textDecoration = if (completed) TextDecoration.LineThrough else TextDecoration.None,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        if (habit.description.isNotBlank()) {
          Text(
            text = habit.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (!habit.reminderTime.isNullOrBlank()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Filled.AccessTime,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(13.dp),
              )
              Spacer(Modifier.width(3.dp))
              Text(
                text = habit.reminderTime,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }
          Text(
            text = "${habit.targetDaysPerWeek}h/minggu",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (streakDays > 0) {
            Text(
              text = "• Streak ${streakDays}h",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.secondary,
            )
          }
        }
      }

      IconButton(
        onClick = onEdit,
        modifier = Modifier.testTag("habit_edit_${habit.id}"),
      ) {
        Icon(
          imageVector = Icons.Filled.Edit,
          contentDescription = "Ubah ${habit.title}",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }
}
