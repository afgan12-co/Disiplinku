package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.MainActivity
import com.example.data.prefs.UserPreferencesRepository
import com.example.data.prefs.WidgetHabitItem
import com.example.data.prefs.WidgetSnapshot

class DisiplinWidgetReceiver : GlanceAppWidgetReceiver() {
  override val glanceAppWidget: GlanceAppWidget = DisiplinWidget()
}

class DisiplinWidget : GlanceAppWidget() {
  override val sizeMode: SizeMode = SizeMode.Exact

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val prefsRepo = UserPreferencesRepository(context)
    val initialSnapshot = prefsRepo.getWidgetSnapshot()

    provideContent {
      val snapshot by prefsRepo.widgetSnapshotFlow.collectAsState(initial = initialSnapshot)
      GlanceTheme {
        DisiplinWidgetContent(snapshot = snapshot)
      }
    }
  }

  override fun onCompositionError(
    context: Context,
    glanceId: GlanceId,
    appWidgetId: Int,
    throwable: Throwable,
  ) {
    val fallback = RemoteViews(context.packageName, android.R.layout.simple_list_item_1).apply {
      setTextViewText(android.R.id.text1, "Buka DisiplinKu untuk melihat kebiasaan hari ini")
    }
    AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, fallback)
  }
}

@Composable
private fun DisiplinWidgetContent(snapshot: WidgetSnapshot) {
  val bgColor = ColorProvider(Color(0xFFF7F5F0))
  val cardColor = ColorProvider(Color(0xFFFFFFFF))
  val emerald = ColorProvider(Color(0xFF1B5E4B))
  val emeraldSoft = ColorProvider(Color(0xFFE3F2EC))
  val amber = ColorProvider(Color(0xFFC86D3B))
  val amberSoft = ColorProvider(Color(0xFFFDF0E7))
  val inkPrimary = ColorProvider(Color(0xFF1A221F))
  val inkMuted = ColorProvider(Color(0xFF5D6B66))

  Column(
    modifier = GlanceModifier
      .fillMaxSize()
      .background(bgColor)
      .cornerRadius(20.dp)
      .padding(12.dp)
  ) {
    // Header Row
    Row(
      modifier = GlanceModifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(
        modifier = GlanceModifier
          .defaultWeight()
          .clickable(actionStartActivity<MainActivity>())
      ) {
        Text(
          text = "DisiplinKu",
          style = TextStyle(
            color = emerald,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
          ),
        )
        Text(
          text = if (snapshot.totalCount > 0) {
            "${snapshot.completedCount}/${snapshot.totalCount} kebiasaan selesai"
          } else {
            "Ketuk untuk mulai kebiasaan"
          },
          style = TextStyle(
            color = inkMuted,
            fontSize = 11.sp,
          ),
        )
      }

      // Streak Badge
      Box(
        modifier = GlanceModifier
          .background(amberSoft)
          .cornerRadius(12.dp)
          .padding(horizontal = 8.dp, vertical = 4.dp)
          .clickable(actionStartActivity<MainActivity>())
      ) {
        Text(
          text = "Streak ${snapshot.streakDays}h",
          style = TextStyle(
            color = amber,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
          ),
        )
      }
    }

    Spacer(modifier = GlanceModifier.height(8.dp))

    // Inspiring Quote Strip (interactive: tap to cycle quote)
    Row(
      modifier = GlanceModifier
        .fillMaxWidth()
        .background(emeraldSoft)
        .cornerRadius(12.dp)
        .padding(horizontal = 10.dp, vertical = 6.dp)
        .clickable(actionRunCallback<NextQuoteAction>()),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "\"${snapshot.quoteText}\"",
        style = TextStyle(
          color = emerald,
          fontSize = 11.sp,
          fontWeight = FontWeight.Medium,
        ),
        maxLines = 2,
        modifier = GlanceModifier.defaultWeight(),
      )
      Spacer(modifier = GlanceModifier.width(6.dp))
      Text(
        text = "↻",
        style = TextStyle(
          color = emerald,
          fontSize = 14.sp,
          fontWeight = FontWeight.Bold,
        ),
      )
    }

    Spacer(modifier = GlanceModifier.height(8.dp))

    // Interactive Habit Checklist
    if (snapshot.items.isEmpty()) {
      Box(
        modifier = GlanceModifier
          .fillMaxWidth()
          .defaultWeight()
          .background(cardColor)
          .cornerRadius(14.dp)
          .padding(12.dp)
          .clickable(actionStartActivity<MainActivity>()),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "Buka DisiplinKu untuk menambah pola kebiasaan harian Anda",
          style = TextStyle(color = inkMuted, fontSize = 12.sp),
        )
      }
    } else {
      Column(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
        snapshot.items.take(4).forEachIndexed { index, item ->
          if (index > 0) Spacer(modifier = GlanceModifier.height(5.dp))
          WidgetHabitRow(
            item = item,
            cardColor = cardColor,
            emerald = emerald,
            emeraldSoft = emeraldSoft,
            inkPrimary = inkPrimary,
            inkMuted = inkMuted,
          )
        }
      }
    }
  }
}

@Composable
private fun WidgetHabitRow(
  item: WidgetHabitItem,
  cardColor: ColorProvider,
  emerald: ColorProvider,
  emeraldSoft: ColorProvider,
  inkPrimary: ColorProvider,
  inkMuted: ColorProvider,
) {
  Row(
    modifier = GlanceModifier
      .fillMaxWidth()
      .background(if (item.completed) emeraldSoft else cardColor)
      .cornerRadius(12.dp)
      .padding(horizontal = 10.dp, vertical = 7.dp)
      .clickable(
        actionRunCallback<ToggleHabitWidgetAction>(
          actionParametersOf(KEY_HABIT_ID to item.id)
        )
      ),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = if (item.completed) "✓" else "○",
      style = TextStyle(
        color = if (item.completed) emerald else inkMuted,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
      ),
    )
    Spacer(modifier = GlanceModifier.width(8.dp))
    Text(
      text = item.title,
      style = TextStyle(
        color = if (item.completed) emerald else inkPrimary,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
      ),
      maxLines = 1,
      modifier = GlanceModifier.defaultWeight(),
    )
    Spacer(modifier = GlanceModifier.width(6.dp))
    Text(
      text = item.timeSlotLabel,
      style = TextStyle(
        color = inkMuted,
        fontSize = 10.sp,
      ),
    )
  }
}

class ToggleHabitWidgetAction : ActionCallback {
  override suspend fun onAction(
    context: Context,
    glanceId: GlanceId,
    parameters: ActionParameters,
  ) {
    val habitId = parameters[KEY_HABIT_ID] ?: return
    WidgetSyncHelper.toggleHabitFromWidget(context, habitId)
  }
}

class NextQuoteAction : ActionCallback {
  override suspend fun onAction(
    context: Context,
    glanceId: GlanceId,
    parameters: ActionParameters,
  ) {
    WidgetSyncHelper.cycleQuoteFromWidget(context)
  }
}

private val KEY_HABIT_ID = ActionParameters.Key<String>("habit_id")
