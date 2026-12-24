package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.DayScheduleEntity
import com.example.domain.DateUtils
import com.example.ui.theme.MacroTheme

@Composable
fun WeeklySplitEditor(
  schedule: List<DayScheduleEntity>,
  cheatBonusCalories: Int,
  onToggleCheatDay: (Int) -> Unit,
  onBonusChange: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptics = LocalHaptics.current
  val maxCalories = (schedule.maxOfOrNull { it.targetCalories } ?: 2400).coerceAtLeast(1800)
  val weeklyTotal = schedule.sumOf { it.targetCalories }
  val cheatCount = schedule.count { it.isCheatDay }

  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "Weekly budget",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onBackground,
      )
      Text(
        text = "%,d kcal".format(weeklyTotal),
        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
        color = MaterialTheme.colorScheme.primary,
      )
    }

    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = if (cheatCount == 0) {
        "Tap 1 or 2 days below to reserve cheat meals/days. Other days adjust automatically."
      } else {
        "$cheatCount cheat day${if (cheatCount > 1) "s" else ""} selected (+$cheatBonusCalories kcal). Other days lowered to stay on target."
      },
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Spacer(modifier = Modifier.height(14.dp))

    // Animated Monday–Sunday bar chart
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .height(118.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Bottom,
    ) {
      schedule.sortedBy { it.dayOfWeek }.forEach { day ->
        val ratio = (day.targetCalories.toFloat() / maxCalories).coerceIn(0.25f, 1f)
        val barHeight by animateDpAsState(
          targetValue = (ratio * 78f).dp,
          animationSpec = spring(dampingRatio = 0.72f),
          label = "day_bar_${day.dayOfWeek}",
        )
        val barColor = if (day.isCheatDay) MacroTheme.colors.cheat else MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)

        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(10.dp))
            .clickable {
              haptics.tick()
              onToggleCheatDay(day.dayOfWeek)
            }
            .padding(vertical = 4.dp),
        ) {
          Text(
            text = "${day.targetCalories}",
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            color = if (day.isCheatDay) MacroTheme.colors.cheat else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Box(
            modifier = Modifier
              .width(24.dp)
              .height(barHeight)
              .clip(RoundedCornerShape(8.dp))
              .background(barColor)
              .then(
                if (day.isCheatDay) {
                  Modifier.border(1.dp, MacroTheme.colors.cheat, RoundedCornerShape(8.dp))
                } else {
                  Modifier
                },
              ),
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = DateUtils.dayShortNames.getOrElse(day.dayOfWeek) { day.dayName.take(3) },
            style = MaterialTheme.typography.labelSmall.copy(
              fontWeight = if (day.isCheatDay) FontWeight.Bold else FontWeight.Medium,
            ),
            color = if (day.isCheatDay) MacroTheme.colors.cheat else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(10.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "Cheat day extra allowance",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = "+$cheatBonusCalories kcal",
        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
        color = MacroTheme.colors.cheat,
      )
    }

    Slider(
      value = cheatBonusCalories.toFloat(),
      onValueChange = { onBonusChange((it.toInt() / 50) * 50) },
      valueRange = 200f..900f,
      colors = SliderDefaults.colors(
        thumbColor = MacroTheme.colors.cheat,
        activeTrackColor = MacroTheme.colors.cheat,
        inactiveTrackColor = MacroTheme.colors.inputBg,
      ),
    )
  }
}
