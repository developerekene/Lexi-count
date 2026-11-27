package com.devekene.lexicount.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devekene.lexicount.domain.SentenceBucket
import com.devekene.lexicount.domain.TextAnalyzer
import com.devekene.lexicount.ui.DailyBarPoint
import com.devekene.lexicount.ui.theme.TabularCounterStyle
import kotlin.math.max

@Composable
fun GoalProgressBar(
  current: Int,
  goal: Int,
  modifier: Modifier = Modifier,
  trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
  fillColor: Color = MaterialTheme.colorScheme.primary,
  completedColor: Color = MaterialTheme.colorScheme.tertiary,
) {
  val safeGoal = max(1, goal)
  val rawProgress = (current.toFloat() / safeGoal.toFloat()).coerceIn(0f, 1f)
  val animatedProgress by animateFloatAsState(
    targetValue = rawProgress,
    animationSpec = tween(durationMillis = 300),
    label = "goal_progress",
  )
  val activeColor = if (current >= safeGoal) completedColor else fillColor

  Canvas(
    modifier = modifier
      .fillMaxWidth()
      .height(8.dp)
      .clip(RoundedCornerShape(4.dp))
  ) {
    drawRoundRect(
      color = trackColor,
      size = size,
      cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
    )
    if (animatedProgress > 0f) {
      drawRoundRect(
        color = activeColor,
        size = Size(width = size.width * animatedProgress, height = size.height),
        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
      )
    }
  }
}

@Composable
fun ReadabilityGauge(
  score: Float,
  label: String,
  modifier: Modifier = Modifier,
) {
  val clamped = score.coerceIn(0f, 100f)
  val animatedScore by animateFloatAsState(
    targetValue = clamped,
    animationSpec = tween(durationMillis = 450),
    label = "readability_gauge",
  )
  val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
  val primaryColor = MaterialTheme.colorScheme.primary
  val tertiaryColor = MaterialTheme.colorScheme.tertiary
  val secondaryColor = MaterialTheme.colorScheme.secondary

  val gaugeColor = when {
    clamped >= 65f -> primaryColor
    clamped >= 40f -> secondaryColor
    else -> tertiaryColor
  }

  Column(
    modifier = modifier,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      contentAlignment = Alignment.BottomCenter,
      modifier = Modifier.size(width = 164.dp, height = 94.dp),
    ) {
      Canvas(modifier = Modifier.matchParentSize().padding(8.dp)) {
        val strokeWidth = 14.dp.toPx()
        val arcSize = Size(size.width, size.height * 2f - strokeWidth)
        val topLeft = Offset(0f, strokeWidth / 2f)

        drawArc(
          color = trackColor,
          startAngle = 180f,
          sweepAngle = 180f,
          useCenter = false,
          topLeft = topLeft,
          size = arcSize,
          style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )
        drawArc(
          color = gaugeColor,
          startAngle = 180f,
          sweepAngle = (animatedScore / 100f) * 180f,
          useCenter = false,
          topLeft = topLeft,
          size = arcSize,
          style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )
      }
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(bottom = 4.dp),
      ) {
        Text(
          text = TextAnalyzer.formatDecimal(clamped, 1),
          style = TabularCounterStyle.copy(fontSize = 26.sp),
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = gaugeColor,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }
  }
}

@Composable
fun SentencePacingChart(
  buckets: List<SentenceBucket>,
  modifier: Modifier = Modifier,
) {
  val maxCount = max(1, buckets.maxOfOrNull { it.count } ?: 1)
  val barColor = MaterialTheme.colorScheme.primary
  val accentColor = MaterialTheme.colorScheme.tertiary
  val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh

  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .height(112.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.Bottom,
    ) {
      buckets.forEachIndexed { idx, bucket ->
        val ratio = (bucket.count.toFloat() / maxCount.toFloat()).coerceIn(0f, 1f)
        val fill = if (idx == buckets.lastIndex && bucket.count > 0) accentColor else barColor
        Column(
          modifier = Modifier.weight(1f),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Bottom,
        ) {
          Text(
            text = bucket.count.toString(),
            style = TabularCounterStyle.copy(fontSize = 12.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(Modifier.height(4.dp))
          Canvas(
            modifier = Modifier
              .fillMaxWidth()
              .height(76.dp)
          ) {
            val barWidth = size.width * 0.62f
            val left = (size.width - barWidth) / 2f
            drawRoundRect(
              color = trackColor,
              topLeft = Offset(left, 0f),
              size = Size(barWidth, size.height),
              cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
            )
            if (ratio > 0f) {
              val h = (size.height * ratio).coerceAtLeast(8.dp.toPx())
              drawRoundRect(
                color = fill,
                topLeft = Offset(left, size.height - h),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
              )
            }
          }
        }
      }
    }
    Spacer(Modifier.height(8.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      buckets.forEach { bucket ->
        Column(
          modifier = Modifier.weight(1f),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = bucket.label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
          )
          Text(
            text = bucket.rangeLabel,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
          )
        }
      }
    }
  }
}

@Composable
fun WeeklyActivityChart(
  points: List<DailyBarPoint>,
  dailyTarget: Int,
  modifier: Modifier = Modifier,
) {
  val peak = max(dailyTarget, points.maxOfOrNull { it.wordsWritten } ?: dailyTarget).coerceAtLeast(100)
  val primaryColor = MaterialTheme.colorScheme.primary
  val todayColor = MaterialTheme.colorScheme.tertiary
  val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
  val goalLineColor = MaterialTheme.colorScheme.outline

  Column(modifier = modifier.fillMaxWidth()) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(126.dp)
    ) {
      Canvas(modifier = Modifier.matchParentSize()) {
        val targetRatio = (dailyTarget.toFloat() / peak.toFloat()).coerceIn(0.08f, 0.95f)
        val goalY = size.height * (1f - targetRatio)
        drawLine(
          color = goalLineColor.copy(alpha = 0.7f),
          start = Offset(0f, goalY),
          end = Offset(size.width, goalY),
          strokeWidth = 1.5.dp.toPx(),
          pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
        )
      }

      Row(
        modifier = Modifier.matchParentSize(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom,
      ) {
        points.forEach { pt ->
          val ratio = (pt.wordsWritten.toFloat() / peak.toFloat()).coerceIn(0f, 1f)
          val barColor = when {
            pt.isToday -> todayColor
            pt.wordsWritten >= dailyTarget -> primaryColor
            else -> primaryColor.copy(alpha = 0.6f)
          }
          Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Bottom,
          ) {
            if (pt.wordsWritten > 0) {
              Text(
                text = if (pt.wordsWritten >= 1000) "${pt.wordsWritten / 1000}k" else pt.wordsWritten.toString(),
                style = TabularCounterStyle.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(Modifier.height(2.dp))
            }
            Canvas(
              modifier = Modifier
                .fillMaxWidth()
                .height(98.dp)
            ) {
              val w = size.width * 0.56f
              val left = (size.width - w) / 2f
              drawRoundRect(
                color = trackColor.copy(alpha = 0.55f),
                topLeft = Offset(left, 0f),
                size = Size(w, size.height),
                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
              )
              if (ratio > 0f) {
                val h = (size.height * ratio).coerceAtLeast(6.dp.toPx())
                drawRoundRect(
                  color = barColor,
                  topLeft = Offset(left, size.height - h),
                  size = Size(w, h),
                  cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                )
              }
            }
          }
        }
      }
    }

    Spacer(Modifier.height(6.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      points.forEach { pt ->
        Text(
          text = pt.dayLabel,
          modifier = Modifier.weight(1f),
          textAlign = TextAlign.Center,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = if (pt.isToday) FontWeight.Bold else FontWeight.Medium,
          color = if (pt.isToday) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}
