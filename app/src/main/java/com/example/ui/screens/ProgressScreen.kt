package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.data.model.DailyEvaluationEntity
import com.example.data.model.DailyStatPoint
import com.example.ui.DashboardContent
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ProgressScreen(content: DashboardContent) {
  val summary = content.summary
  val recentEvaluations = content.evaluations.take(7).reversed()

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // 1. KPI Summary Grid (2x2)
    item {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          MetricTile(
            title = "Streak Aktif",
            value = "${summary.currentStreakDays} Hari",
            icon = Icons.Filled.LocalFireDepartment,
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.weight(1f),
          )
          MetricTile(
            title = "Rekor Terbaik",
            value = "${summary.bestStreakDays} Hari",
            icon = Icons.Filled.EmojiEvents,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.weight(1f),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          MetricTile(
            title = "Konsistensi 7H",
            value = "${(summary.weeklyAverageRate * 100).roundToInt()}%",
            icon = Icons.Filled.TrendingUp,
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier.weight(1f),
          )
          MetricTile(
            title = "Skor Evaluasi",
            value = if (summary.totalEvaluationsCount > 0) {
              String.format(Locale.getDefault(), "%.1f / 5", summary.averageEvaluationScore)
            } else {
              "—"
            },
            icon = Icons.Filled.Star,
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
          )
        }
      }
    }

    // 2. 7-Day Consistency Bar Chart
    item {
      Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      ) {
        Column(
          modifier = Modifier.padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = "Grafik Kemajuan 7 Hari Terakhir",
            style = MaterialTheme.typography.titleMedium,
          )
          Text(
            text = "Persentase penyelesaian kebiasaan harian dari hari ke hari.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          WeeklyBarChart(points = summary.last7Days)
        }
      }
    }

    // 3. 28-Day Discipline Consistency Heatmap
    item {
      Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      ) {
        Column(
          modifier = Modifier.padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = "Peta Konsistensi 28 Hari",
            style = MaterialTheme.typography.titleMedium,
          )
          Text(
            text = "Semakin pekat warnanya, semakin tinggi kedisiplinan Anda pada hari tersebut.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          ConsistencyHeatmap(points = summary.last28Days)
        }
      }
    }

    // 4. Daily Evaluation Score Trend Line Chart
    if (recentEvaluations.size >= 2) {
      item {
        Card(
          shape = RoundedCornerShape(22.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = "Tren Skor Evaluasi Harian",
              style = MaterialTheme.typography.titleMedium,
            )
            EvaluationTrendChart(evaluations = recentEvaluations)
          }
        }
      }
    }

    // 5. Per-Habit Performance Breakdown
    item {
      Text(
        text = "Konsistensi Per Kebiasaan (14 Hari)",
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = 4.dp),
      )
    }

    if (summary.habitPerformances.isEmpty()) {
      item {
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Text(
            text = "Belum ada kebiasaan aktif untuk dianalisis.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(18.dp),
          )
        }
      }
    } else {
      items(summary.habitPerformances, key = { it.habit.id }) { perf ->
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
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
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
              ) {
                Icon(
                  imageVector = perf.habit.iconEnum.toVector(),
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                  text = perf.habit.title,
                  style = MaterialTheme.typography.titleSmall,
                )
              }
              Text(
                text = "${(perf.rateLast14Days * 100).roundToInt()}%",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            LinearProgressIndicator(
              progress = { perf.rateLast14Days },
              modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50)),
              strokeCap = StrokeCap.Round,
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "${perf.completedLast14Days}/14 hari selesai",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = "Streak: ${perf.currentStreak}h • Rekor: ${perf.bestStreak}h",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun MetricTile(
  title: String,
  value: String,
  icon: ImageVector,
  containerColor: androidx.compose.ui.graphics.Color,
  contentColor: androidx.compose.ui.graphics.Color,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier,
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = containerColor),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = contentColor,
        modifier = Modifier.size(22.dp),
      )
      Text(
        text = value,
        style = MaterialTheme.typography.headlineSmall,
        color = contentColor,
      )
      Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = contentColor.copy(alpha = 0.85f),
      )
    }
  }
}

@Composable
private fun WeeklyBarChart(points: List<DailyStatPoint>) {
  val barColor = MaterialTheme.colorScheme.primary
  val todayBarColor = MaterialTheme.colorScheme.secondary
  val trackColor = MaterialTheme.colorScheme.surfaceVariant

  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Canvas(
      modifier = Modifier
        .fillMaxWidth()
        .height(160.dp)
    ) {
      if (points.isEmpty()) return@Canvas
      val slotWidth = size.width / points.size
      val barWidth = (slotWidth * 0.48f).coerceAtMost(36.dp.toPx())
      val chartHeight = size.height

      // Reference horizontal guide lines
      listOf(0.5f, 1f).forEach { level ->
        val y = chartHeight * (1f - level)
        drawLine(
          color = trackColor,
          start = Offset(0f, y),
          end = Offset(size.width, y),
          strokeWidth = 1.dp.toPx(),
        )
      }

      points.forEachIndexed { idx, point ->
        val left = idx * slotWidth + (slotWidth - barWidth) / 2f
        // Background track bar
        drawRoundRect(
          color = trackColor.copy(alpha = 0.55f),
          topLeft = Offset(left, 0f),
          size = Size(barWidth, chartHeight),
          cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
        )
        // Filled progress bar
        val filledHeight = (chartHeight * point.rate.coerceIn(0f, 1f))
        if (filledHeight > 0f) {
          drawRoundRect(
            color = if (idx == points.lastIndex) todayBarColor else barColor,
            topLeft = Offset(left, chartHeight - filledHeight),
            size = Size(barWidth, filledHeight),
            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
          )
        }
      }
    }

    Row(modifier = Modifier.fillMaxWidth()) {
      points.forEachIndexed { idx, point ->
        Column(
          modifier = Modifier.weight(1f),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = point.dayLabel,
            style = MaterialTheme.typography.labelSmall,
            color = if (idx == points.lastIndex) {
              MaterialTheme.colorScheme.secondary
            } else {
              MaterialTheme.colorScheme.onSurfaceVariant
            },
          )
          Text(
            text = "${(point.rate * 100).roundToInt()}%",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    }
  }
}

@Composable
private fun ConsistencyHeatmap(points: List<DailyStatPoint>) {
  val rows = points.chunked(7)
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    rows.forEach { week ->
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        week.forEach { day ->
          val cellColor = when {
            day.rate >= 0.9f -> MaterialTheme.colorScheme.primary
            day.rate >= 0.5f -> MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
            day.rate > 0f -> MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)
            else -> MaterialTheme.colorScheme.surfaceVariant
          }
          val textColor = if (day.rate >= 0.5f) {
            MaterialTheme.colorScheme.onPrimary
          } else {
            MaterialTheme.colorScheme.onSurfaceVariant
          }
          Box(
            modifier = Modifier
              .weight(1f)
              .aspectRatio(1f)
              .clip(RoundedCornerShape(8.dp))
              .background(cellColor),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = day.dayLabel,
              style = MaterialTheme.typography.labelSmall,
              color = textColor,
            )
          }
        }
      }
    }
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.End,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "Kurang",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(Modifier.width(6.dp))
      listOf(0f, 0.3f, 0.65f, 1f).forEach { alpha ->
        Surface(
          color = if (alpha == 0f) {
            MaterialTheme.colorScheme.surfaceVariant
          } else {
            MaterialTheme.colorScheme.primary.copy(alpha = alpha)
          },
          shape = RoundedCornerShape(4.dp),
          modifier = Modifier
            .padding(horizontal = 2.dp)
            .size(12.dp),
        ) {}
      }
      Spacer(Modifier.width(6.dp))
      Text(
        text = "Penuh",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun EvaluationTrendChart(evaluations: List<DailyEvaluationEntity>) {
  val lineColor = MaterialTheme.colorScheme.tertiary
  val gridColor = MaterialTheme.colorScheme.surfaceVariant
  val dotInner = MaterialTheme.colorScheme.surface

  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Canvas(
      modifier = Modifier
        .fillMaxWidth()
        .height(120.dp)
    ) {
      if (evaluations.size < 2) return@Canvas
      val stepX = size.width / (evaluations.size - 1).coerceAtLeast(1)
      val padY = 12.dp.toPx()
      val usableH = (size.height - padY * 2).coerceAtLeast(1f)

      (1..5).forEach { score ->
        val y = padY + usableH * (1f - (score - 1) / 4f)
        drawLine(
          color = gridColor,
          start = Offset(0f, y),
          end = Offset(size.width, y),
          strokeWidth = 1.dp.toPx(),
        )
      }

      val path = Path()
      val coords = evaluations.mapIndexed { idx, eval ->
        val x = idx * stepX
        val normalized = ((eval.disciplineScore - 1).coerceIn(0L, 4L)) / 4f
        val y = padY + usableH * (1f - normalized)
        Offset(x, y)
      }

      coords.forEachIndexed { idx, pt ->
        if (idx == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
      }
      drawPath(
        path = path,
        color = lineColor,
        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
      )
      coords.forEach { pt ->
        drawCircle(color = lineColor, radius = 6.dp.toPx(), center = pt)
        drawCircle(color = dotInner, radius = 2.5.dp.toPx(), center = pt)
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      evaluations.forEach { eval ->
        Text(
          text = eval.dateKey.takeLast(5),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}
