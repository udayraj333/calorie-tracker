package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.DayScheduleEntity
import com.example.data.local.FoodLogEntity
import com.example.data.local.UserProfileEntity
import com.example.data.local.WaterLogEntity
import com.example.data.local.WorkoutLogEntity
import com.example.domain.MealSlot
import com.example.ui.components.AnimatedCalorieRing
import com.example.ui.components.AnimatedCounterText
import com.example.ui.components.AnimatedMacroBar
import com.example.ui.components.LocalHaptics
import com.example.ui.theme.MacroTheme
import java.io.File
import kotlin.math.abs

@Composable
fun DashboardScreen(
  profile: UserProfileEntity?,
  todaySchedule: DayScheduleEntity?,
  foodLogs: List<FoodLogEntity>,
  workoutLogs: List<WorkoutLogEntity>,
  waterLog: WaterLogEntity?,
  onEditFoodLog: (FoodLogEntity) -> Unit,
  onDeleteFoodLog: (FoodLogEntity) -> Unit,
  onDeleteWorkoutLog: (WorkoutLogEntity) -> Unit,
  onAdjustWater: (Int) -> Unit,
  onToggleCheatDay: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptics = LocalHaptics.current

  val targetCalories = todaySchedule?.targetCalories ?: profile?.targetCalories ?: 1950
  val targetProtein = todaySchedule?.proteinGrams ?: profile?.targetProteinGrams ?: 145
  val targetCarbs = todaySchedule?.carbsGrams ?: profile?.targetCarbsGrams ?: 200
  val targetFats = todaySchedule?.fatsGrams ?: profile?.targetFatsGrams ?: 63
  val isCheatDay = todaySchedule?.isCheatDay == true

  val eatenCalories = foodLogs.sumOf { it.calories }
  val exerciseCalories = workoutLogs.sumOf { it.caloriesBurned }
  val eatenProtein = foodLogs.sumOf { it.proteinGrams }.toInt()
  val eatenCarbs = foodLogs.sumOf { it.carbsGrams }.toInt()
  val eatenFats = foodLogs.sumOf { it.fatsGrams }.toInt()

  val waterConsumed = waterLog?.consumedMl ?: 0
  val waterGoal = waterLog?.goalMl ?: profile?.waterGoalMl ?: 2800
  val waterProgress by animateFloatAsState(
    targetValue = (waterConsumed.toFloat() / waterGoal.coerceAtLeast(1)).coerceIn(0f, 1f),
    animationSpec = tween(420),
    label = "water_fill",
  )

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // 1. Hero Calories Remaining Card (Screenshot 1)
    item {
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = MacroTheme.colors.cardBg,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("calories_remaining_card"),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 20.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Calories remaining",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onBackground,
            )
            AnimatedVisibility(visible = isCheatDay) {
              Row {
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                  shape = RoundedCornerShape(50),
                  color = MacroTheme.colors.cheat.copy(alpha = 0.18f),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Celebration,
                      contentDescription = null,
                      tint = MacroTheme.colors.cheat,
                      modifier = Modifier.size(13.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                      text = "Cheat day",
                      style = MaterialTheme.typography.labelSmall,
                      color = MacroTheme.colors.cheat,
                    )
                  }
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(18.dp))

          AnimatedCalorieRing(
            eaten = eatenCalories,
            exercise = exerciseCalories,
            target = targetCalories,
            ringSize = 212.dp,
            strokeWidth = 15.dp,
          )

          Spacer(modifier = Modifier.height(22.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
          ) {
            CalorieStatItem(label = "Eaten", value = eatenCalories)
            CalorieStatItem(label = "Exercise", value = exerciseCalories)
            CalorieStatItem(label = "Target", value = targetCalories)
          }
        }
      }
    }

    // 2. Three Side-by-Side Macro Cards (Screenshot 1)
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        MacroCard(
          label = "Protein",
          remaining = targetProtein - eatenProtein,
          target = targetProtein,
          eaten = eatenProtein,
          color = MacroTheme.colors.protein,
          trackColor = MacroTheme.colors.proteinTrack,
          modifier = Modifier.weight(1f),
        )
        MacroCard(
          label = "Carbs",
          remaining = targetCarbs - eatenCarbs,
          target = targetCarbs,
          eaten = eatenCarbs,
          color = MacroTheme.colors.carbs,
          trackColor = MacroTheme.colors.carbsTrack,
          modifier = Modifier.weight(1f),
        )
        MacroCard(
          label = "Fats",
          remaining = targetFats - eatenFats,
          target = targetFats,
          eaten = eatenFats,
          color = MacroTheme.colors.fats,
          trackColor = MacroTheme.colors.fatsTrack,
          modifier = Modifier.weight(1f),
        )
      }
    }

    // 3. Compact Hydration & Cheat Day Pill Strip
    item {
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = MacroTheme.colors.cardBg,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
          ) {
            Box(
              modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(MacroTheme.colors.water.copy(alpha = 0.16f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Filled.WaterDrop,
                contentDescription = "Water",
                tint = MacroTheme.colors.water,
                modifier = Modifier.size(18.dp),
              )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = String.format(java.util.Locale.US, "%.1f / %.1f L", waterConsumed / 1000f, waterGoal / 1000f),
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onBackground,
              )
              Spacer(modifier = Modifier.height(4.dp))
              LinearProgressIndicator(
                progress = { waterProgress },
                modifier = Modifier
                  .fillMaxWidth(0.9f)
                  .height(5.dp)
                  .clip(RoundedCornerShape(3.dp)),
                color = MacroTheme.colors.water,
                trackColor = MacroTheme.colors.inputBg,
              )
            }
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = {
                haptics.tick()
                onAdjustWater(-250)
              },
              modifier = Modifier.testTag("water_minus_button"),
            ) {
              Icon(Icons.Filled.Remove, contentDescription = "Remove 250ml water", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            }
            IconButton(
              onClick = {
                haptics.confirm()
                onAdjustWater(250)
              },
              modifier = Modifier.testTag("water_plus_button"),
            ) {
              Icon(Icons.Filled.Add, contentDescription = "Add 250ml water", tint = MacroTheme.colors.water, modifier = Modifier.size(20.dp))
            }
            Surface(
              shape = RoundedCornerShape(50),
              color = if (isCheatDay) MacroTheme.colors.cheat.copy(alpha = 0.22f) else MacroTheme.colors.inputBg,
              modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable {
                  haptics.confirm()
                  onToggleCheatDay()
                }
                .testTag("dashboard_cheat_toggle"),
            ) {
              Text(
                text = if (isCheatDay) "Cheat ON" else "Cheat",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (isCheatDay) MacroTheme.colors.cheat else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
              )
            }
          }
        }
      }
    }

    // 4. Today's Log Header
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 6.dp, start = 2.dp, end = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Today's Log",
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onBackground,
        )
        if (foodLogs.isNotEmpty() || workoutLogs.isNotEmpty()) {
          Text(
            text = "${foodLogs.size + workoutLogs.size} entries",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    // 5. Log Entries grouped by Meal Slot or Empty State (Screenshot 1)
    if (foodLogs.isEmpty() && workoutLogs.isEmpty()) {
      item {
        Surface(
          shape = RoundedCornerShape(22.dp),
          color = MacroTheme.colors.cardBg,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("empty_log_card"),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 24.dp, vertical = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = "No entries yet",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = "Tap Log to add food or a workout",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
          }
        }
      }
    } else {
      val grouped = foodLogs.groupBy { MealSlot.fromName(it.mealSlot) }
        .toSortedMap(compareBy { it.sortOrder })

      grouped.forEach { (slot, items) ->
        item(key = "slot_${slot.name}") {
          Surface(
            shape = RoundedCornerShape(22.dp),
            color = MacroTheme.colors.cardBg,
            modifier = Modifier
              .fillMaxWidth()
              .animateContentSize(),
          ) {
            Column(modifier = Modifier.padding(14.dp)) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = slot.label,
                  style = MaterialTheme.typography.titleSmall,
                  color = MaterialTheme.colorScheme.primary,
                )
                Text(
                  text = "${items.sumOf { it.calories }} kcal",
                  style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Spacer(modifier = Modifier.height(8.dp))
              items.forEachIndexed { index, entry ->
                FoodLogRow(
                  entry = entry,
                  onClick = {
                    haptics.click()
                    onEditFoodLog(entry)
                  },
                  onDelete = {
                    haptics.reject()
                    onDeleteFoodLog(entry)
                  },
                )
                if (index < items.lastIndex) {
                  Spacer(modifier = Modifier.height(8.dp))
                }
              }
            }
          }
        }
      }

      if (workoutLogs.isNotEmpty()) {
        item(key = "slot_workouts") {
          Surface(
            shape = RoundedCornerShape(22.dp),
            color = MacroTheme.colors.cardBg,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(14.dp)) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "Workouts & Activity",
                  style = MaterialTheme.typography.titleSmall,
                  color = MacroTheme.colors.carbs,
                )
                Text(
                  text = "-${workoutLogs.sumOf { it.caloriesBurned }} kcal",
                  style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                  color = MacroTheme.colors.carbs,
                )
              }
              Spacer(modifier = Modifier.height(8.dp))
              workoutLogs.forEachIndexed { idx, w ->
                WorkoutLogRow(
                  entry = w,
                  onDelete = {
                    haptics.reject()
                    onDeleteWorkoutLog(w)
                  },
                )
                if (idx < workoutLogs.lastIndex) Spacer(modifier = Modifier.height(8.dp))
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CalorieStatItem(label: String, value: Int) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    AnimatedCounterText(
      targetValue = value,
      style = MaterialTheme.typography.titleLarge,
      color = MaterialTheme.colorScheme.onBackground,
    )
    Spacer(modifier = Modifier.height(2.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun MacroCard(
  label: String,
  remaining: Int,
  target: Int,
  eaten: Int,
  color: Color,
  trackColor: Color,
  modifier: Modifier = Modifier,
) {
  val isOver = remaining < 0
  val progress = if (target <= 0) 0f else (eaten.toFloat() / target).coerceIn(0f, 1f)
  Surface(
    shape = RoundedCornerShape(20.dp),
    color = MacroTheme.colors.cardBg,
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(8.dp))
      AnimatedCounterText(
        targetValue = abs(remaining),
        suffix = "g",
        style = MaterialTheme.typography.titleLarge,
        color = if (isOver) MacroTheme.colors.danger else MaterialTheme.colorScheme.onBackground,
      )
      Text(
        text = if (isOver) "over" else "left",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(12.dp))
      AnimatedMacroBar(
        progress = progress,
        fillColor = color,
        trackColor = trackColor,
        modifier = Modifier
          .fillMaxWidth()
          .height(6.dp),
      )
    }
  }
}

@Composable
private fun FoodLogRow(
  entry: FoodLogEntity,
  onClick: () -> Unit,
  onDelete: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MacroTheme.colors.inputBg,
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .clickable(onClick = onClick)
      .testTag("food_log_row_${entry.id}"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      val photoFile = entry.localPhotoPath?.let { File(it) }?.takeIf { it.exists() }
      if (photoFile != null) {
        AsyncImage(
          model = photoFile,
          contentDescription = entry.foodName,
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(12.dp)),
        )
      } else {
        Box(
          modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MacroTheme.colors.secondaryCardBg),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = if (entry.sourceType in setOf("photo", "live_video", "video", "describe")) {
              Icons.Filled.AutoAwesome
            } else {
              Icons.Filled.Restaurant
            },
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
        }
      }

      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = entry.foodName,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onBackground,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "${entry.calories} kcal · P ${entry.proteinGrams.toInt()}g · C ${entry.carbsGrams.toInt()}g · F ${entry.fatsGrams.toInt()}g",
          style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      IconButton(onClick = onDelete) {
        Icon(
          imageVector = Icons.Filled.DeleteOutline,
          contentDescription = "Delete ${entry.foodName}",
          tint = MacroTheme.colors.danger.copy(alpha = 0.85f),
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }
}

@Composable
private fun WorkoutLogRow(
  entry: WorkoutLogEntity,
  onDelete: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MacroTheme.colors.inputBg,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .size(44.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(MacroTheme.colors.carbs.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Filled.FitnessCenter,
          contentDescription = null,
          tint = MacroTheme.colors.carbs,
          modifier = Modifier.size(20.dp),
        )
      }
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = entry.title,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onBackground,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        val details = buildString {
          append("${entry.caloriesBurned} kcal burned")
          if (entry.durationMinutes > 0) append(" · ${entry.durationMinutes} min")
          if (entry.stepsCount > 0) append(" · %,d steps".format(entry.stepsCount))
        }
        Text(
          text = details,
          style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      IconButton(onClick = onDelete) {
        Icon(
          imageVector = Icons.Filled.DeleteOutline,
          contentDescription = "Delete ${entry.title}",
          tint = MacroTheme.colors.danger.copy(alpha = 0.85f),
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }
}
