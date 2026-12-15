package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.MotivationalQuote

object NotificationHelper {
  const val CHANNEL_ID = "disiplinku_reminders"
  const val NOTIFICATION_ID_MORNING = 1001
  const val NOTIFICATION_ID_EVENING = 1002
  const val NOTIFICATION_ID_TEST = 1003

  fun createNotificationChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val name = context.getString(R.string.reminder_channel_name)
      val descriptionText = context.getString(R.string.reminder_channel_desc)
      val importance = NotificationManager.IMPORTANCE_DEFAULT
      val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
        description = descriptionText
      }
      val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      notificationManager.createNotificationChannel(channel)
    }
  }

  fun hasNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS
      ) == PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  fun showMotivationNotification(
    context: Context,
    quote: MotivationalQuote,
    isEveningEval: Boolean,
    pendingHabitCount: Int,
    notificationId: Int = if (isEveningEval) NOTIFICATION_ID_EVENING else NOTIFICATION_ID_MORNING,
  ): Boolean {
    if (!hasNotificationPermission(context)) return false
    createNotificationChannel(context)

    val intent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val pendingIntent = PendingIntent.getActivity(
      context,
      notificationId,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val title = if (isEveningEval) {
      "Waktunya Evaluasi Harian"
    } else if (pendingHabitCount > 0) {
      "Pengingat Disiplin • $pendingHabitCount Kebiasaan Menunggu"
    } else {
      "Awali Hari dengan Pola Teratur"
    }

    val body = "\"${quote.text}\" — ${quote.author}"

    val notification = NotificationCompat.Builder(context, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_launcher_art)
      .setContentTitle(title)
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setPriority(NotificationCompat.PRIORITY_DEFAULT)
      .setContentIntent(pendingIntent)
      .setAutoCancel(true)
      .build()

    NotificationManagerCompat.from(context).notify(notificationId, notification)
    return true
  }
}
