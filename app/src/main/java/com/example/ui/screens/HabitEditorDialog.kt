package com.example.ui.screens

import android.app.TimePickerDialog
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.HabitEntity
import com.example.data.model.HabitIconType
import com.example.data.model.TimeOfDaySlot
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HabitEditorDialog(
  initialHabit: HabitEntity?,
  onDismiss: () -> Unit,
  onSave: (
    title: String,
    description: String,
    timeOfDay: TimeOfDaySlot,
    iconType: HabitIconType,
    reminderTime: String?,
    targetDaysPerWeek: Int,
  ) -> Unit,
  onDelete: ((String) -> Unit)? = null,
) {
  val context = LocalContext.current
  var title by remember(initialHabit) { mutableStateOf(initialHabit?.title ?: "") }
  var description by remember(initialHabit) { mutableStateOf(initialHabit?.description ?: "") }
  var selectedSlot by remember(initialHabit) {
    mutableStateOf(initialHabit?.slotEnum ?: TimeOfDaySlot.PAGI)
  }
  var selectedIcon by remember(initialHabit) {
    mutableStateOf(initialHabit?.iconEnum ?: HabitIconType.CHECK)
  }
  var targetDays by remember(initialHabit) {
    mutableIntStateOf((initialHabit?.targetDaysPerWeek ?: 7L).toInt().coerceIn(1, 7))
  }
  var hasReminder by remember(initialHabit) {
    mutableStateOf(!initialHabit?.reminderTime.isNullOrBlank())
  }
  var reminderHour by remember(initialHabit) {
    val parts = initialHabit?.reminderTime?.split(":")
    mutableIntStateOf(parts?.getOrNull(0)?.toIntOrNull() ?: 6)
  }
  var reminderMinute by remember(initialHabit) {
    val parts = initialHabit?.reminderTime?.split(":")
    mutableIntStateOf(parts?.getOrNull(1)?.toIntOrNull() ?: 30)
  }
  var titleError by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = stringResource(
            if (initialHabit == null) R.string.add_habit else R.string.edit_habit
          ),
          style = MaterialTheme.typography.titleLarge,
        )
        if (initialHabit != null && onDelete != null) {
          IconButton(
            onClick = { onDelete(initialHabit.id) },
            modifier = Modifier.testTag("delete_habit_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.DeleteOutline,
              contentDescription = "Hapus kebiasaan",
              tint = MaterialTheme.colorScheme.error,
            )
          }
        }
      }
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
            if (it.length <= 80) {
              title = it
              titleError = false
            }
          },
          label = { Text("Nama Kebiasaan") },
          placeholder = { Text("Contoh: Olahraga pagi 20 menit") },
          singleLine = true,
          isError = titleError,
          supportingText = if (titleError) {
            { Text("Nama kebiasaan tidak boleh kosong") }
          } else null,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("habit_title_input"),
        )

        OutlinedTextField(
          value = description,
          onValueChange = { if (it.length <= 200) description = it },
          label = { Text("Catatan / Pemicu (opsional)") },
          placeholder = { Text("Contoh: Segera setelah bangun tidur") },
          maxLines = 2,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("habit_desc_input"),
        )

        Text(
          text = "Waktu Rutinitas",
          style = MaterialTheme.typography.labelLarge,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          TimeOfDaySlot.entries.forEach { slot ->
            FilterChip(
              selected = selectedSlot == slot,
              onClick = { selectedSlot = slot },
              label = { Text(slot.label) },
              leadingIcon = {
                Icon(
                  imageVector = slot.toVector(),
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
              },
            )
          }
        }

        Text(
          text = "Ikon Kategori",
          style = MaterialTheme.typography.labelLarge,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          HabitIconType.entries.forEach { iconType ->
            val selected = selectedIcon == iconType
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = if (selected) {
                MaterialTheme.colorScheme.primaryContainer
              } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
              },
              modifier = Modifier
                .size(48.dp)
                .clickable { selectedIcon = iconType },
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = iconType.toVector(),
                  contentDescription = iconType.label,
                  tint = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                  } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                  },
                )
              }
            }
          }
        }

        Column {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "Target Mingguan",
              style = MaterialTheme.typography.labelLarge,
            )
            Text(
              text = "$targetDays hari / minggu",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          Slider(
            value = targetDays.toFloat(),
            onValueChange = { targetDays = it.roundToInt().coerceIn(1, 7) },
            valueRange = 1f..7f,
            steps = 5,
          )
        }

        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
          shape = RoundedCornerShape(14.dp),
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Filled.AccessTime,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                  text = "Jadwal Pengingat",
                  style = MaterialTheme.typography.titleSmall,
                )
              }
              Switch(
                checked = hasReminder,
                onCheckedChange = { hasReminder = it },
              )
            }
            if (hasReminder) {
              Spacer(Modifier.height(8.dp))
              OutlinedButton(
                onClick = {
                  TimePickerDialog(
                    context,
                    { _, h, m ->
                      reminderHour = h
                      reminderMinute = m
                    },
                    reminderHour,
                    reminderMinute,
                    true,
                  ).show()
                },
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = String.format(
                    Locale.getDefault(),
                    "Pukul %02d:%02d",
                    reminderHour,
                    reminderMinute,
                  )
                )
              }
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (title.isBlank()) {
            titleError = true
            return@Button
          }
          val reminderStr = if (hasReminder) {
            String.format(Locale.US, "%02d:%02d", reminderHour, reminderMinute)
          } else {
            null
          }
          onSave(title, description, selectedSlot, selectedIcon, reminderStr, targetDays)
        },
        modifier = Modifier.testTag("save_habit_button"),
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
