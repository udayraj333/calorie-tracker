package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.DayScheduleEntity
import com.example.data.local.UserProfileEntity
import com.example.data.local.WeightReadingEntity
import com.example.domain.ActivityLevel
import com.example.domain.DateUtils
import com.example.domain.GoalType
import com.example.domain.NutritionCalculator
import com.example.domain.WeeklyPace
import com.example.domain.WeightUnit
import com.example.ui.components.LocalHaptics
import com.example.ui.components.WeeklySplitEditor
import com.example.ui.theme.MacroTheme
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BodyScreen(
  profile: UserProfileEntity?,
  weightReadings: List<WeightReadingEntity>,
  weeklySchedule: List<DayScheduleEntity>,
  weightUnit: WeightUnit,
  onSaveManualTargets: (Int, Int, Int, Int) -> Unit,
  onSaveBodyBasics: (
    heightCm: Double,
    weightKg: Double,
    activityLevel: ActivityLevel,
    goalType: GoalType,
    weeklyPace: WeeklyPace,
    cheatBonusCalories: Int,
    cheatDays: Set<Int>,
    recalculateTargets: Boolean,
  ) -> Unit,
  onAddWeightReading: (String, Double) -> Unit,
  onDeleteWeightReading: (WeightReadingEntity) -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptics = LocalHaptics.current

  val initialCal = profile?.targetCalories ?: 1950
  val initialP = profile?.targetProteinGrams ?: 145
  val initialC = profile?.targetCarbsGrams ?: 200
  val initialF = profile?.targetFatsGrams ?: 63

  var calText by remember(initialCal) { mutableStateOf(initialCal.toString()) }
  var proteinText by remember(initialP) { mutableStateOf(initialP.toString()) }
  var carbsText by remember(initialC) { mutableStateOf(initialC.toString()) }
  var fatsText by remember(initialF) { mutableStateOf(initialF.toString()) }

  val targetsDirty = calText != initialCal.toString() ||
    proteinText != initialP.toString() ||
    carbsText != initialC.toString() ||
    fatsText != initialF.toString()

  val latestReading = weightReadings.firstOrNull()
  val currentWeightKg = latestReading?.weightKg ?: profile?.currentWeightKg ?: 75.0
  var heightText by remember(profile?.heightCm) { mutableStateOf((profile?.heightCm ?: 175.0).toInt().toString()) }
  var activityLevel by remember(profile?.activityLevel) { mutableStateOf(ActivityLevel.fromName(profile?.activityLevel)) }
  var goalType by remember(profile?.goalType) { mutableStateOf(GoalType.fromName(profile?.goalType)) }
  var weeklyPace by remember(profile?.weeklyPace) { mutableStateOf(WeeklyPace.fromName(profile?.weeklyPace)) }
  var cheatBonus by remember(profile?.cheatBonusCalories) { mutableIntStateOf(profile?.cheatBonusCalories ?: 450) }
  var cheatDays by remember(weeklySchedule) {
    mutableStateOf(weeklySchedule.filter { it.isCheatDay }.map { it.dayOfWeek }.toSet())
  }

  var activityExpanded by remember { mutableStateOf(false) }
  var goalExpanded by remember { mutableStateOf(false) }
  var showAddReadingDialog by remember { mutableStateOf(false) }
  var showCheatPlanner by remember { mutableStateOf(false) }

  val heightCm = heightText.toDoubleOrNull()?.coerceIn(100.0, 240.0) ?: (profile?.heightCm ?: 175.0)
  val bmiInfo = remember(currentWeightKg, heightCm) { NutritionCalculator.calculateBmi(currentWeightKg, heightCm) }

  val previewTargets = remember(calText, proteinText, carbsText, fatsText) {
    com.example.domain.MacroTargets(
      calText.toIntOrNull() ?: initialCal,
      proteinText.toIntOrNull() ?: initialP,
      carbsText.toIntOrNull() ?: initialC,
      fatsText.toIntOrNull() ?: initialF,
    )
  }
  val previewSchedule = remember(previewTargets, cheatDays, cheatBonus) {
    NutritionCalculator.buildWeeklySchedule(previewTargets, cheatDays, cheatBonus)
  }

  val fieldColors = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = MacroTheme.colors.inputBorder,
    focusedContainerColor = Color.Transparent,
    unfocusedContainerColor = Color.Transparent,
    focusedLabelColor = MaterialTheme.colorScheme.primary,
    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    focusedTextColor = MaterialTheme.colorScheme.onBackground,
    unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
  )

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Header matching Screenshot 4
    item {
      Column(modifier = Modifier.padding(horizontal = 2.dp)) {
        Text(
          text = "Body & goals",
          style = MaterialTheme.typography.headlineLarge,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "Track composition and set calorie and macro targets.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    // 1. Daily Targets Card (Screenshot 4)
    item {
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = MacroTheme.colors.cardBg,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(20.dp)) {
          Text("Daily targets", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
          Spacer(modifier = Modifier.height(14.dp))

          OutlinedTextField(
            value = calText,
            onValueChange = { calText = it.filter(Char::isDigit) },
            label = { Text("Calories (kcal)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth(),
          )
          Spacer(modifier = Modifier.height(12.dp))
          OutlinedTextField(
            value = proteinText,
            onValueChange = { proteinText = it.filter(Char::isDigit) },
            label = { Text("Protein (g)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth(),
          )
          Spacer(modifier = Modifier.height(12.dp))
          OutlinedTextField(
            value = carbsText,
            onValueChange = { carbsText = it.filter(Char::isDigit) },
            label = { Text("Carbs (g)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth(),
          )
          Spacer(modifier = Modifier.height(12.dp))
          OutlinedTextField(
            value = fatsText,
            onValueChange = { fatsText = it.filter(Char::isDigit) },
            label = { Text("Fats (g)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth(),
          )

          Spacer(modifier = Modifier.height(16.dp))
          Button(
            onClick = {
              haptics.confirm()
              onSaveManualTargets(
                calText.toIntOrNull() ?: initialCal,
                proteinText.toIntOrNull() ?: initialP,
                carbsText.toIntOrNull() ?: initialC,
                fatsText.toIntOrNull() ?: initialF,
              )
            },
            enabled = targetsDirty,
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
              containerColor = MacroTheme.colors.secondaryCardBg,
              contentColor = MaterialTheme.colorScheme.onBackground,
              disabledContainerColor = MacroTheme.colors.inputBg,
              disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            ),
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp)
              .testTag("save_manual_targets_button"),
          ) {
            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Save manual targets", style = MaterialTheme.typography.titleSmall)
          }

          Spacer(modifier = Modifier.height(14.dp))
          Text(
            text = "Manual targets are applied across your dashboard. Personalized target calculation starts fresh from your body data and does not use these values. Consult a qualified health professional before changing health targets.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(16.dp))
          Button(
            onClick = {
              haptics.confirm()
              val mappedPace = when (goalType) {
                GoalType.LOSE -> if (weeklyPace.goalType == GoalType.LOSE) weeklyPace else WeeklyPace.LOSE_0_5
                GoalType.MAINTAIN -> WeeklyPace.MAINTAIN
                GoalType.GAIN -> if (weeklyPace.goalType == GoalType.GAIN) weeklyPace else WeeklyPace.GAIN_0_25
              }
              onSaveBodyBasics(heightCm, currentWeightKg, activityLevel, goalType, mappedPace, cheatBonus, cheatDays, true)
            },
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp)
              .testTag("calculate_targets_button"),
          ) {
            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Calculate personalized targets", style = MaterialTheme.typography.titleMedium)
          }
        }
      }
    }

    // 2. Body Composition Card (Screenshot 5)
    item {
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = MacroTheme.colors.cardBg,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(20.dp)) {
          Text("Body composition", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "Latest reading · ${latestReading?.dateIso ?: DateUtils.todayIso()}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(14.dp))

          Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(
              shape = RoundedCornerShape(18.dp),
              color = MacroTheme.colors.inputBg,
              modifier = Modifier.weight(1f),
            ) {
              Column(modifier = Modifier.padding(16.dp)) {
                Text("Weight", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = weightUnit.formatWeight(currentWeightKg),
                  style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                  color = MaterialTheme.colorScheme.onBackground,
                )
              }
            }
            val bmiColor = when (bmiInfo.category) {
              "Normal" -> MacroTheme.colors.carbs
              "Underweight" -> MacroTheme.colors.water
              "Overweight" -> MacroTheme.colors.fats
              else -> MacroTheme.colors.protein
            }
            Surface(
              shape = RoundedCornerShape(18.dp),
              color = MacroTheme.colors.inputBg,
              modifier = Modifier.weight(1f),
            ) {
              Column(modifier = Modifier.padding(16.dp)) {
                Text("BMI · ${bmiInfo.category}", style = MaterialTheme.typography.labelMedium, color = bmiColor)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = String.format(Locale.US, "%.1f", bmiInfo.bmi),
                  style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                  color = MaterialTheme.colorScheme.onBackground,
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(14.dp))
          OutlinedButton(
            onClick = {
              haptics.click()
              showAddReadingDialog = true
            },
            shape = RoundedCornerShape(50),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("add_weight_reading_button"),
          ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Add a reading", color = MaterialTheme.colorScheme.onBackground)
          }
        }
      }
    }

    // 3. Body Basics Card (Screenshots 5 & 6)
    item {
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = MacroTheme.colors.cardBg,
        modifier = Modifier
          .fillMaxWidth()
          .animateContentSize(),
      ) {
        Column(modifier = Modifier.padding(20.dp)) {
          Text("Body basics", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
          Spacer(modifier = Modifier.height(14.dp))

          OutlinedTextField(
            value = String.format(Locale.US, "%.1f", currentWeightKg),
            onValueChange = {},
            readOnly = true,
            label = { Text("Current weight (kg)") },
            shape = RoundedCornerShape(14.dp),
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth(),
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "Synced from the latest reading (${latestReading?.dateIso ?: DateUtils.todayIso()})",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          Spacer(modifier = Modifier.height(12.dp))
          OutlinedTextField(
            value = heightText,
            onValueChange = { heightText = it.filter(Char::isDigit).take(3) },
            label = { Text("Height (cm)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth(),
          )

          Spacer(modifier = Modifier.height(14.dp))
          ExposedDropdownMenuBox(
            expanded = activityExpanded,
            onExpandedChange = { activityExpanded = !activityExpanded },
          ) {
            OutlinedTextField(
              value = activityLevel.title,
              onValueChange = {},
              readOnly = true,
              label = { Text("Typical overall activity") },
              trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = activityExpanded) },
              shape = RoundedCornerShape(14.dp),
              colors = fieldColors,
              modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable),
            )
            ExposedDropdownMenu(
              expanded = activityExpanded,
              onDismissRequest = { activityExpanded = false },
              modifier = Modifier.background(MacroTheme.colors.secondaryCardBg),
            ) {
              ActivityLevel.entries.forEach { level ->
                DropdownMenuItem(
                  text = {
                    Column {
                      Text(level.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                      Text(level.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                  },
                  onClick = {
                    haptics.tick()
                    activityLevel = level
                    activityExpanded = false
                  },
                )
              }
            }
          }
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = activityLevel.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          Spacer(modifier = Modifier.height(14.dp))
          ExposedDropdownMenuBox(
            expanded = goalExpanded,
            onExpandedChange = { goalExpanded = !goalExpanded },
          ) {
            OutlinedTextField(
              value = goalType.label,
              onValueChange = {},
              readOnly = true,
              label = { Text("Goal") },
              trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = goalExpanded) },
              shape = RoundedCornerShape(14.dp),
              colors = fieldColors,
              modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable),
            )
            ExposedDropdownMenu(
              expanded = goalExpanded,
              onDismissRequest = { goalExpanded = false },
              modifier = Modifier.background(MacroTheme.colors.secondaryCardBg),
            ) {
              GoalType.entries.forEach { option ->
                DropdownMenuItem(
                  text = { Text(option.label, color = MaterialTheme.colorScheme.onBackground) },
                  onClick = {
                    haptics.tick()
                    goalType = option
                    weeklyPace = when (option) {
                      GoalType.LOSE -> WeeklyPace.LOSE_0_5
                      GoalType.MAINTAIN -> WeeklyPace.MAINTAIN
                      GoalType.GAIN -> WeeklyPace.GAIN_0_25
                    }
                    goalExpanded = false
                  },
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(14.dp))
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = MacroTheme.colors.inputBg,
            modifier = Modifier
              .fillMaxWidth()
              .clickable {
                haptics.tick()
                showCheatPlanner = !showCheatPlanner
              },
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Cheat meal weekly split (${cheatDays.size} day${if (cheatDays.size == 1) "" else "s"})",
                style = MaterialTheme.typography.titleSmall,
                color = MacroTheme.colors.cheat,
              )
              Text(
                text = if (showCheatPlanner) "Hide" else "Edit",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }

          AnimatedVisibility(visible = showCheatPlanner) {
            WeeklySplitEditor(
              schedule = previewSchedule,
              cheatBonusCalories = cheatBonus,
              onToggleCheatDay = { idx ->
                cheatDays = when {
                  idx in cheatDays -> cheatDays - idx
                  cheatDays.size >= 2 -> (cheatDays.drop(1) + idx).toSet()
                  else -> cheatDays + idx
                }
              },
              onBonusChange = { cheatBonus = it },
              modifier = Modifier.padding(top = 14.dp),
            )
          }
        }
      }
    }

    // Save body data button matching Screenshot 6
    item {
      Button(
        onClick = {
          haptics.confirm()
          onSaveBodyBasics(heightCm, currentWeightKg, activityLevel, goalType, weeklyPace, cheatBonus, cheatDays, false)
        },
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("save_body_data_button"),
      ) {
        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("Save body data", style = MaterialTheme.typography.titleMedium)
      }
    }

    // 4. Reading History Card (Screenshot 6)
    item {
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = MacroTheme.colors.cardBg,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(20.dp)) {
          Text("Reading history", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
          Spacer(modifier = Modifier.height(12.dp))
          if (weightReadings.isEmpty()) {
            Text(
              text = "No weight readings yet.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          } else {
            weightReadings.forEachIndexed { idx, reading ->
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column {
                  Text(
                    text = reading.dateIso,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onBackground,
                  )
                  Text(
                    text = "${weightUnit.formatWeight(reading.weightKg)} · BMI ${String.format(Locale.US, "%.1f", reading.bmi)}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                IconButton(
                  onClick = {
                    haptics.reject()
                    onDeleteWeightReading(reading)
                  },
                ) {
                  Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = "Delete reading",
                    tint = MacroTheme.colors.danger,
                  )
                }
              }
              if (idx < weightReadings.lastIndex) {
                HorizontalDivider(color = MacroTheme.colors.divider)
              }
            }
          }
        }
      }
    }
  }

  if (showAddReadingDialog) {
    var inputWeight by remember { mutableStateOf(String.format(Locale.US, "%.1f", currentWeightKg)) }
    AlertDialog(
      onDismissRequest = { showAddReadingDialog = false },
      containerColor = MacroTheme.colors.cardBg,
      title = { Text("Add weight reading", color = MaterialTheme.colorScheme.onBackground) },
      text = {
        OutlinedTextField(
          value = inputWeight,
          onValueChange = { inputWeight = it.filter { c -> c.isDigit() || c == '.' } },
          label = { Text("Weight (kg)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          colors = fieldColors,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            val w = inputWeight.toDoubleOrNull()
            if (w != null && w in 25.0..250.0) {
              haptics.confirm()
              onAddWeightReading(DateUtils.todayIso(), w)
              showAddReadingDialog = false
            }
          },
          shape = RoundedCornerShape(50),
        ) { Text("Save") }
      },
      dismissButton = {
        TextButton(onClick = { showAddReadingDialog = false }) { Text("Cancel") }
      },
    )
  }
}
