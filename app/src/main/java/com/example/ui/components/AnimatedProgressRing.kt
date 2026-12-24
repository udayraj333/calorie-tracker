package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.MacroTheme

@Composable
fun AnimatedCalorieRing(
  eaten: Int,
  exercise: Int,
  target: Int,
  modifier: Modifier = Modifier,
  ringSize: Dp = 212.dp,
  strokeWidth: Dp = 15.dp,
) {
  val remaining = (target + exercise) - eaten
  val isOver = remaining < 0
  val targetProgress = if (target + exercise <= 0) {
    0f
  } else {
    (eaten.toFloat() / (target + exercise).coerceAtLeast(1)).coerceIn(0f, 1f)
  }

  var playedInitial by remember { mutableStateOf(false) }
  LaunchedEffect(Unit) { playedInitial = true }

  val animatedProgress by animateFloatAsState(
    targetValue = if (playedInitial) targetProgress else 0f,
    animationSpec = tween(durationMillis = 820, easing = FastOutSlowInEasing),
    label = "calorie_ring_sweep",
  )

  val trackColor = MacroTheme.colors.ringTrack
  val primaryAccent = MaterialTheme.colorScheme.primary
  val fabAccent = MacroTheme.colors.fabBlue
  val dangerColor = MacroTheme.colors.danger
  val ringColors = if (isOver) listOf(dangerColor, Color(0xFFF59E0B)) else listOf(fabAccent, primaryAccent)

  Box(
    modifier = modifier.size(ringSize),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val strokePx = strokeWidth.toPx()
      val inset = strokePx / 2f
      val arcSize = Size(size.width - strokePx, size.height - strokePx)

      // Background track
      drawArc(
        color = trackColor,
        startAngle = 0f,
        sweepAngle = 360f,
        useCenter = false,
        topLeft = Offset(inset, inset),
        size = arcSize,
        style = Stroke(width = strokePx, cap = StrokeCap.Round),
      )

      // Active sweep
      if (animatedProgress > 0.005f) {
        drawArc(
          brush = Brush.sweepGradient(colors = ringColors),
          startAngle = -90f,
          sweepAngle = animatedProgress * 360f,
          useCenter = false,
          topLeft = Offset(inset, inset),
          size = arcSize,
          style = Stroke(width = strokePx, cap = StrokeCap.Round),
        )
      }
    }

    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      AnimatedCounterText(
        targetValue = kotlin.math.abs(remaining),
        style = MaterialTheme.typography.displayMedium,
        color = if (isOver) dangerColor else MaterialTheme.colorScheme.onBackground,
      )
      Text(
        text = if (isOver) "kcal over" else "kcal left",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
fun AnimatedMacroBar(
  progress: Float,
  fillColor: Color,
  trackColor: Color,
  modifier: Modifier = Modifier,
) {
  var played by remember { mutableStateOf(false) }
  LaunchedEffect(Unit) { played = true }

  val animated by animateFloatAsState(
    targetValue = if (played) progress.coerceIn(0f, 1f) else 0f,
    animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing),
    label = "macro_bar_fill",
  )

  Canvas(modifier = modifier) {
    val h = size.height
    val radius = h / 2f
    drawRoundRect(
      color = trackColor,
      cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius, radius),
    )
    val fillW = (size.width * animated).coerceAtLeast(if (size.width > h) h else size.width)
    // Always draw at least a crisp dot indicator on the left when empty like Screenshot 1
    if (animated <= 0.01f) {
      drawCircle(
        color = fillColor,
        radius = h * 0.45f,
        center = Offset(size.width - h * 0.6f, h / 2f),
      )
    } else {
      drawRoundRect(
        color = fillColor,
        size = Size(fillW, h),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius, radius),
      )
    }
  }
}
