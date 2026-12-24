package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.CoachMessageEntity
import com.example.domain.DailyChartPoint
import com.example.ui.components.LocalHaptics
import com.example.ui.theme.MacroTheme
import com.example.ui.viewmodel.WeeklyOverviewStats
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun ProgressScreen(
  weeklyPoints: List<DailyChartPoint>,
  monthlyPoints: List<DailyChartPoint>,
  weeklyOverview: WeeklyOverviewStats,
  coachMessages: List<CoachMessageEntity>,
  isCoachLoading: Boolean,
  coachError: String?,
  onGenerateInsight: () -> Unit,
  onSendFollowUp: (String) -> Unit,
  onClearCoachChat: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptics = LocalHaptics.current
  var isWeekly by remember { mutableStateOf(true) }
  var showCoachSheet by remember { mutableStateOf(false) }

  val activePoints = if (isWeekly) weeklyPoints else monthlyPoints

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // 1. AI Progress Coach Card (Screenshot 3)
    item {
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = MacroTheme.colors.cardBg,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(20.dp)) {
          Text(
            text = "AI Progress Coach",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "Generate an insight from your charts, then ask follow-up questions in a dedicated chat.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(16.dp))
          Button(
            onClick = {
              haptics.confirm()
              showCoachSheet = true
              if (coachMessages.isEmpty()) {
                onGenerateInsight()
              }
            },
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp)
              .testTag("generate_insight_button"),
          ) {
            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = if (coachMessages.isEmpty()) "Generate insight" else "Open coach chat",
              style = MaterialTheme.typography.titleMedium,
            )
          }
        }
      }
    }

    // 2. Segmented Pill Toggle (Weekly / Monthly) (Screenshot 3)
    item {
      Surface(
        shape = RoundedCornerShape(50),
        color = MacroTheme.colors.cardBg,
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .border(1.dp, MacroTheme.colors.inputBorder, RoundedCornerShape(50)),
      ) {
        Row(modifier = Modifier.fillMaxSize()) {
          SegmentPill(
            label = "Weekly",
            selected = isWeekly,
            onClick = {
              if (!isWeekly) {
                haptics.tick()
                isWeekly = true
              }
            },
            modifier = Modifier
              .weight(1f)
              .testTag("segment_weekly"),
          )
          Box(
            modifier = Modifier
              .width(1.dp)
              .height(48.dp)
              .background(MacroTheme.colors.inputBorder),
          )
          SegmentPill(
            label = "Monthly",
            selected = !isWeekly,
            onClick = {
              if (isWeekly) {
                haptics.tick()
                isWeekly = false
              }
            },
            modifier = Modifier
              .weight(1f)
              .testTag("segment_monthly"),
          )
        }
      }
    }

    // 3. Calories Eaten vs Target Chart Card (Screenshot 3)
    item {
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = MacroTheme.colors.cardBg,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(20.dp)) {
          Text(
            text = "Calories Eaten vs Target",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Spacer(modifier = Modifier.height(14.dp))

          AnimatedContent(
            targetState = activePoints,
            transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
            label = "chart_timeframe",
          ) { points ->
            InteractiveCaloriesChart(points = points)
          }
        }
      }
    }

    // 4. Weekly Overview Card
    item {
      val budgetProgress by animateFloatAsState(
        targetValue = (weeklyOverview.totalEaten.toFloat() / weeklyOverview.weeklyBudget.coerceAtLeast(1)).coerceIn(0f, 1f),
        animationSpec = tween(700),
        label = "weekly_budget_bar",
      )
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = MacroTheme.colors.cardBg,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(20.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Weekly Overview",
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onBackground,
            )
            if (weeklyOverview.cheatDaysCount > 0) {
              Surface(shape = RoundedCornerShape(50), color = MacroTheme.colors.cheat.copy(alpha = 0.16f)) {
                Text(
                  text = "${weeklyOverview.cheatDaysCount} cheat day${if (weeklyOverview.cheatDaysCount > 1) "s" else ""}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MacroTheme.colors.cheat,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
            }
          }
          Spacer(modifier = Modifier.height(14.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "%,d eaten".format(weeklyOverview.totalEaten),
              style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
              color = MacroTheme.colors.chartOrange,
            )
            Text(
              text = "of %,d kcal budget".format(weeklyOverview.weeklyBudget),
              style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Spacer(modifier = Modifier.height(8.dp))
          LinearProgressIndicator(
            progress = { budgetProgress },
            modifier = Modifier
              .fillMaxWidth()
              .height(8.dp)
              .clip(RoundedCornerShape(4.dp)),
            color = if (weeklyOverview.remainingBudget < 0) MacroTheme.colors.danger else MacroTheme.colors.chartOrange,
            trackColor = MacroTheme.colors.inputBg,
          )
          Spacer(modifier = Modifier.height(16.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            OverviewMiniStat(
              label = "Weekly left",
              value = "%,d kcal".format(weeklyOverview.remainingBudget),
              color = if (weeklyOverview.remainingBudget < 0) MacroTheme.colors.danger else MacroTheme.colors.carbs,
            )
            OverviewMiniStat(
              label = "Avg protein",
              value = "${weeklyOverview.averageProtein.roundToInt()} g/day",
              color = MacroTheme.colors.protein,
            )
            OverviewMiniStat(
              label = "Days logged",
              value = "${weeklyOverview.daysLogged} / 7",
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }
    }
  }

  if (showCoachSheet) {
    CoachChatSheet(
      messages = coachMessages,
      isLoading = isCoachLoading,
      errorMessage = coachError,
      onDismiss = { showCoachSheet = false },
      onSend = onSendFollowUp,
      onRegenerate = onGenerateInsight,
      onClear = onClearCoachChat,
    )
  }
}

@Composable
private fun SegmentPill(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier
      .fillMaxSize()
      .background(if (selected) MacroTheme.colors.aiBanner else Color.Transparent)
      .clickable(onClick = onClick),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.Center,
  ) {
    if (selected) {
      Icon(
        imageVector = Icons.Filled.Check,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.size(16.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
    }
    Text(
      text = label,
      style = MaterialTheme.typography.titleSmall.copy(
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
      ),
      color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun InteractiveCaloriesChart(points: List<DailyChartPoint>) {
  if (points.isEmpty()) {
    Box(modifier = Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
      Text("Log meals to see your chart", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    return
  }

  val haptics = LocalHaptics.current
  var selectedIdx by remember(points.size) { mutableIntStateOf((points.size - 1).coerceAtLeast(0)) }
  var revealed by remember(points.size) { mutableStateOf(false) }
  LaunchedEffect(points.size) { revealed = true }

  val revealProgress by animateFloatAsState(
    targetValue = if (revealed) 1f else 0f,
    animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
    label = "chart_reveal",
  )

  val maxRaw = maxOf(
    points.maxOfOrNull { it.eaten } ?: 0,
    points.maxOfOrNull { it.target } ?: 2000,
    1800,
  )
  val chartMax = ((maxRaw * 1.15) / 100.0).roundToInt() * 100
  val ySteps = listOf(chartMax, (chartMax * 0.75).roundToInt(), (chartMax * 0.5).roundToInt(), (chartMax * 0.25).roundToInt(), 0)

  val orangeColor = MacroTheme.colors.chartOrange
  val targetColor = MacroTheme.colors.chartTarget
  val gridColor = MacroTheme.colors.divider
  val activePoint = points.getOrNull(selectedIdx.coerceIn(0, points.lastIndex))

  Column(modifier = Modifier.fillMaxWidth()) {
    // Label above chart matching "Target (varies)"
    Text(
      text = if (points.any { it.isCheatDay }) "Target (varies)" else "Target (${points.last().target} kcal)",
      style = MaterialTheme.typography.labelSmall,
      color = targetColor,
      modifier = Modifier.padding(start = 46.dp, bottom = 4.dp),
    )

    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(235.dp),
    ) {
      // Y-axis labels column
      Column(
        modifier = Modifier
          .width(44.dp)
          .height(210.dp)
          .align(Alignment.TopStart),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        ySteps.forEach { v ->
          Text(
            text = "$v",
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // Main Canvas Plot Area
      Canvas(
        modifier = Modifier
          .fillMaxWidth()
          .height(210.dp)
          .padding(start = 48.dp, end = 8.dp, top = 6.dp, bottom = 6.dp)
          .align(Alignment.TopStart)
          .pointerInput(points) {
            detectTapGestures { offset ->
              val stepX = if (points.size > 1) size.width.toFloat() / (points.size - 1) else size.width.toFloat()
              val idx = (offset.x / stepX).roundToInt().coerceIn(0, points.lastIndex)
              if (idx != selectedIdx) {
                haptics.tick()
                selectedIdx = idx
              }
            }
          }
          .pointerInput(points) {
            detectHorizontalDragGestures { change, _ ->
              val stepX = if (points.size > 1) size.width.toFloat() / (points.size - 1) else size.width.toFloat()
              val idx = (change.position.x / stepX).roundToInt().coerceIn(0, points.lastIndex)
              if (idx != selectedIdx) {
                haptics.tick()
                selectedIdx = idx
              }
            }
          },
      ) {
        val w = size.width
        val h = size.height
        val count = points.size
        val stepX = if (count > 1) w / (count - 1) else 0f

        fun yFor(value: Int): Float {
          val fraction = (value.toFloat() / chartMax.coerceAtLeast(1)).coerceIn(0f, 1f)
          return h - (fraction * h)
        }

        // Horizontal faint grid lines
        ySteps.forEach { v ->
          val y = yFor(v)
          drawLine(
            color = gridColor,
            start = Offset(0f, y),
            end = Offset(w, y),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)),
          )
        }

        // Dashed Target stepped line
        val targetPath = Path()
        points.forEachIndexed { idx, pt ->
          val x = idx * stepX
          val y = yFor(pt.target)
          if (idx == 0) {
            targetPath.moveTo(x, y)
          } else {
            val prevY = yFor(points[idx - 1].target)
            targetPath.lineTo(x, prevY)
            targetPath.lineTo(x, y)
          }
        }
        drawPath(
          path = targetPath,
          color = targetColor,
          style = Stroke(
            width = 1.6.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f)),
          ),
        )

        // Vertical scrubber line
        val safeIdx = selectedIdx.coerceIn(0, points.lastIndex)
        val scrubX = safeIdx * stepX
        drawLine(
          color = orangeColor.copy(alpha = 0.45f),
          start = Offset(scrubX, 0f),
          end = Offset(scrubX, h),
          strokeWidth = 1.dp.toPx(),
        )

        // Orange Intake Line + Area Fill
        val visibleCount = (points.size * revealProgress).roundToInt().coerceAtLeast(1)
        val intakePath = Path()
        val fillPath = Path()
        for (i in 0 until visibleCount) {
          val x = i * stepX
          val y = yFor(points[i].eaten)
          if (i == 0) {
            intakePath.moveTo(x, y)
            fillPath.moveTo(x, h)
            fillPath.lineTo(x, y)
          } else {
            val prevX = (i - 1) * stepX
            val prevY = yFor(points[i - 1].eaten)
            val midX = (prevX + x) / 2f
            intakePath.cubicTo(midX, prevY, midX, y, x, y)
            fillPath.cubicTo(midX, prevY, midX, y, x, y)
          }
        }
        fillPath.lineTo((visibleCount - 1) * stepX, h)
        fillPath.close()

        drawPath(
          path = fillPath,
          brush = Brush.verticalGradient(
            colors = listOf(orangeColor.copy(alpha = 0.24f), Color.Transparent),
          ),
        )
        drawPath(
          path = intakePath,
          color = orangeColor,
          style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )

        // Nodes
        val showEvery = if (count > 12) 4 else 1
        points.forEachIndexed { idx, pt ->
          if (idx < visibleCount && (idx % showEvery == 0 || idx == safeIdx)) {
            val center = Offset(idx * stepX, yFor(pt.eaten))
            drawCircle(color = orangeColor, radius = if (idx == safeIdx) 5.5.dp.toPx() else 3.8.dp.toPx(), center = center)
            drawCircle(color = Color(0xFF1A1D26), radius = if (idx == safeIdx) 2.5.dp.toPx() else 1.8.dp.toPx(), center = center)
          }
        }
      }

      // Floating dark tooltip matching Screenshot 3
      if (activePoint != null) {
        val diff = activePoint.target - activePoint.eaten
        val diffText = when {
          diff >= 0 -> "Under by $diff kcal"
          else -> "Over by ${abs(diff)} kcal"
        }
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = Color(0xFF232734).copy(alpha = 0.96f),
          shadowElevation = 6.dp,
          modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(start = 24.dp, bottom = 36.dp)
            .border(1.dp, MacroTheme.colors.inputBorder, RoundedCornerShape(14.dp)),
        ) {
          Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(
              text = activePoint.date,
              style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
              color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
              text = "${activePoint.eaten} kcal · target ${activePoint.target}",
              style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = diffText,
              style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
              color = if (diff >= 0) orangeColor else MacroTheme.colors.danger,
            )
          }
        }
      }

      // X-axis label strip (first, middle, last)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(start = 48.dp, end = 8.dp)
          .align(Alignment.BottomStart),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(points.first().shortLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(points[points.size / 2].shortLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(points.last().shortLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }
  }
}

@Composable
private fun OverviewMiniStat(label: String, value: String, color: Color) {
  Column {
    Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(modifier = Modifier.height(2.dp))
    Text(value, style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"), color = color)
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CoachChatSheet(
  messages: List<CoachMessageEntity>,
  isLoading: Boolean,
  errorMessage: String?,
  onDismiss: () -> Unit,
  onSend: (String) -> Unit,
  onRegenerate: () -> Unit,
  onClear: () -> Unit,
) {
  val haptics = LocalHaptics.current
  var input by remember { mutableStateOf("") }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    containerColor = MacroTheme.colors.cardBg,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 420.dp, max = 640.dp)
        .navigationBarsPadding()
        .padding(horizontal = 18.dp)
        .padding(bottom = 16.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Spacer(modifier = Modifier.width(8.dp))
          Text("AI Progress Coach", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
        }
        Row {
          IconButton(onClick = { haptics.tick(); onClear() }) {
            Icon(Icons.Filled.DeleteSweep, contentDescription = "Clear chat", tint = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          IconButton(onClick = onDismiss) {
            Icon(Icons.Filled.Close, contentDescription = "Close")
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      LazyColumn(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (messages.isEmpty() && !isLoading) {
          item {
            Surface(shape = RoundedCornerShape(16.dp), color = MacroTheme.colors.inputBg, modifier = Modifier.fillMaxWidth()) {
              Column(modifier = Modifier.padding(16.dp)) {
                Text("Ready to review your progress.", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                Spacer(modifier = Modifier.height(6.dp))
                Button(onClick = onRegenerate, shape = RoundedCornerShape(50)) {
                  Text("Generate insight")
                }
              }
            }
          }
        }
        items(messages, key = { it.id }) { msg ->
          val isUser = msg.role == "user"
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
          ) {
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = if (isUser) MaterialTheme.colorScheme.primaryContainer else MacroTheme.colors.inputBg,
              modifier = Modifier.fillMaxWidth(if (isUser) 0.85f else 0.96f),
            ) {
              Text(
                text = msg.content,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(12.dp),
              )
            }
          }
        }
        if (isLoading) {
          item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
              CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
              Spacer(modifier = Modifier.width(8.dp))
              Text("Analyzing your charts…", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
        }
        if (errorMessage != null) {
          item {
            Text(errorMessage, style = MaterialTheme.typography.bodySmall, color = MacroTheme.colors.danger)
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = input,
          onValueChange = { input = it },
          label = { Text("Ask a follow-up…") },
          singleLine = true,
          shape = RoundedCornerShape(50),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MacroTheme.colors.inputBorder,
            focusedContainerColor = MacroTheme.colors.inputBg,
            unfocusedContainerColor = MacroTheme.colors.inputBg,
          ),
          modifier = Modifier.weight(1f),
        )
        IconButton(
          onClick = {
            if (input.isNotBlank() && !isLoading) {
              haptics.click()
              val q = input
              input = ""
              onSend(q)
            }
          },
          modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.primary),
        ) {
          Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = MaterialTheme.colorScheme.onPrimary)
        }
      }
    }
  }
}
