package com.example.ui.screens

import android.Manifest
import android.app.TimePickerDialog
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.model.QuoteCategory
import com.example.data.model.ThemeMode
import com.example.notifications.NotificationHelper
import com.example.ui.DashboardContent
import com.example.widget.DisiplinWidgetReceiver
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  content: DashboardContent,
  userEmail: String?,
  userName: String?,
  onSetThemeMode: (ThemeMode) -> Unit,
  onUpdateMorningReminder: (Boolean, Int, Int) -> Unit,
  onUpdateEveningReminder: (Boolean, Int, Int) -> Unit,
  onSetPreferredQuoteCategory: (QuoteCategory?) -> Unit,
  onShowSnackbar: (String) -> Unit,
  onSignOut: () -> Unit,
) {
  val context = LocalContext.current
  val settings = content.reminderSettings
  var hasNotifPermission by remember {
    mutableStateOf(NotificationHelper.hasNotificationPermission(context))
  }

  val notifPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    hasNotifPermission = granted
    if (granted) {
      val shown = NotificationHelper.showMotivationNotification(
        context = context,
        quote = content.activeQuote,
        isEveningEval = false,
        pendingHabitCount = (content.summary.todayTotal - content.summary.todayCompleted).coerceAtLeast(0),
        notificationId = NotificationHelper.NOTIFICATION_ID_TEST,
      )
      if (shown) {
        onShowSnackbar("Notifikasi motivasi inspiratif dikirim!")
      }
    } else {
      onShowSnackbar("Izin notifikasi ditolak. Aktifkan di Pengaturan sistem untuk pengingat harian.")
    }
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // 1. Theme / Dark Mode Card
    item {
      Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      ) {
        Column(
          modifier = Modifier.padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.DarkMode,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(10.dp))
            Text(
              text = "Tampilan & Mode Gelap",
              style = MaterialTheme.typography.titleMedium,
            )
          }
          Text(
            text = "Pilih tema terang, mode gelap yang nyaman di malam hari, atau ikuti pengaturan perangkat.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            ThemeMode.entries.forEachIndexed { idx, mode ->
              SegmentedButton(
                selected = content.themeMode == mode,
                onClick = { onSetThemeMode(mode) },
                shape = SegmentedButtonDefaults.itemShape(
                  index = idx,
                  count = ThemeMode.entries.size,
                ),
                modifier = Modifier.testTag("theme_mode_${mode.name}"),
              ) {
                Text(
                  text = when (mode) {
                    ThemeMode.SYSTEM -> "Sistem"
                    ThemeMode.LIGHT -> "Terang"
                    ThemeMode.DARK -> "Gelap"
                  },
                  style = MaterialTheme.typography.labelMedium,
                )
              }
            }
          }
        }
      }
    }

    // 2. Daily Reminders & Inspiring Motivation Card
    item {
      Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      ) {
        Column(
          modifier = Modifier.padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.NotificationsActive,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.secondary,
            )
            Spacer(Modifier.width(10.dp))
            Text(
              text = "Pengingat Harian & Motivasi",
              style = MaterialTheme.typography.titleMedium,
            )
          }

          if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Surface(
              color = MaterialTheme.colorScheme.secondaryContainer,
              shape = RoundedCornerShape(14.dp),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = "Izinkan notifikasi agar pengingat harian dapat muncul.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                  modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Button(
                  onClick = {
                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                  },
                ) {
                  Text("Izinkan")
                }
              }
            }
          }

          // Morning reminder toggle + time
          ReminderRow(
            title = "Pengingat Rutinitas Pagi",
            subtitle = "Awali pagi dengan kutipan motivasi & daftar kebiasaan",
            enabled = settings.morningEnabled,
            hour = settings.morningHour,
            minute = settings.morningMinute,
            onToggle = { enabled ->
              onUpdateMorningReminder(enabled, settings.morningHour, settings.morningMinute)
            },
            onPickTime = {
              TimePickerDialog(
                context,
                { _, h, m -> onUpdateMorningReminder(settings.morningEnabled, h, m) },
                settings.morningHour,
                settings.morningMinute,
                true,
              ).show()
            },
          )

          // Evening evaluation reminder toggle + time
          ReminderRow(
            title = "Pengingat Evaluasi Malam",
            subtitle = "Refleksi kedisiplinan & rencana perbaikan esok",
            enabled = settings.eveningEvalEnabled,
            hour = settings.eveningHour,
            minute = settings.eveningMinute,
            onToggle = { enabled ->
              onUpdateEveningReminder(enabled, settings.eveningHour, settings.eveningMinute)
            },
            onPickTime = {
              TimePickerDialog(
                context,
                { _, h, m -> onUpdateEveningReminder(settings.eveningEvalEnabled, h, m) },
                settings.eveningHour,
                settings.eveningMinute,
                true,
              ).show()
            },
          )

          Text(
            text = "Tema Motivasi Pengingat",
            style = MaterialTheme.typography.labelLarge,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            FilterChip(
              selected = settings.preferredQuoteCategory == null,
              onClick = { onSetPreferredQuoteCategory(null) },
              label = { Text("Semua Tema") },
            )
            QuoteCategory.entries.forEach { cat ->
              FilterChip(
                selected = settings.preferredQuoteCategory == cat,
                onClick = { onSetPreferredQuoteCategory(cat) },
                label = { Text(cat.label) },
              )
            }
          }

          OutlinedButton(
            onClick = {
              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !NotificationHelper.hasNotificationPermission(context)) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
              } else {
                val shown = NotificationHelper.showMotivationNotification(
                  context = context,
                  quote = content.activeQuote,
                  isEveningEval = false,
                  pendingHabitCount = (content.summary.todayTotal - content.summary.todayCompleted).coerceAtLeast(0),
                  notificationId = NotificationHelper.NOTIFICATION_ID_TEST,
                )
                onShowSnackbar(
                  if (shown) "Notifikasi motivasi inspiratif dikirim!"
                  else "Gagal mengirim notifikasi."
                )
              }
            },
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("test_notification_button"),
          ) {
            Text("Uji Notifikasi Motivasi Sekarang")
          }
        }
      }
    }

    // 3. Interactive Home Screen Widget Card
    item {
      Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      ) {
        Column(
          modifier = Modifier.padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.Widgets,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(10.dp))
            Text(
              text = "Widget Layar Utama Interaktif",
              style = MaterialTheme.typography.titleMedium,
            )
          }
          Text(
            text = "Centang kebiasaan harian, pantau streak, dan ganti kutipan motivasi langsung dari layar utama ponsel Anda.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
            shape = RoundedCornerShape(14.dp),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Text(
                text = "Status Sinkronisasi Widget",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = "${content.summary.todayCompleted}/${content.summary.todayTotal} kebiasaan selesai • Streak ${content.summary.currentStreakDays} hari",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
          Button(
            onClick = {
              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val appWidgetManager = AppWidgetManager.getInstance(context)
                val provider = ComponentName(context, DisiplinWidgetReceiver::class.java)
                if (appWidgetManager.isRequestPinAppWidgetSupported) {
                  appWidgetManager.requestPinAppWidget(provider, null, null)
                  onShowSnackbar("Konfirmasi pemasangan widget pada layar utama Anda.")
                } else {
                  onShowSnackbar("Tekan lama layar utama > Widget > pilih DisiplinKu Hari Ini.")
                }
              } else {
                onShowSnackbar("Tekan lama layar utama > Widget > pilih DisiplinKu Hari Ini.")
              }
            },
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("pin_widget_button"),
          ) {
            Text("Pasang Widget ke Layar Utama")
          }
        }
      }
    }

    // 4. Google Account & Sign Out Card
    item {
      Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      ) {
        Column(
          modifier = Modifier.padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = "Akun Google Tersinkron",
            style = MaterialTheme.typography.titleMedium,
          )
          if (!userName.isNullOrBlank()) {
            Text(
              text = userName,
              style = MaterialTheme.typography.bodyLarge,
            )
          }
          if (!userEmail.isNullOrBlank()) {
            Text(
              text = userEmail,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          OutlinedButton(
            onClick = onSignOut,
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("sign_out_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Logout,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.sign_out))
          }
        }
      }
    }
  }
}

@Composable
private fun ReminderRow(
  title: String,
  subtitle: String,
  enabled: Boolean,
  hour: Int,
  minute: Int,
  onToggle: (Boolean) -> Unit,
  onPickTime: () -> Unit,
) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    shape = RoundedCornerShape(16.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(text = title, style = MaterialTheme.typography.titleSmall)
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = enabled, onCheckedChange = onToggle)
      }
      if (enabled) {
        OutlinedButton(
          onClick = onPickTime,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = String.format(Locale.getDefault(), "Jadwal: Pukul %02d:%02d", hour, minute)
          )
        }
      }
    }
  }
}
