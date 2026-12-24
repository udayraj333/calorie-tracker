package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.ActivityLevel
import com.example.domain.Gender
import com.example.domain.NutritionCalculator
import com.example.domain.WeeklyPace
import com.example.ui.components.LocalHaptics
import com.example.ui.components.WeeklySplitEditor
import com.example.ui.components.pressScale
import com.example.ui.theme.MacroTheme
import java.util.Locale

@Composable
fun OnboardingScreen(
  onTestAiConnection: ((Boolean, String) -> Unit) -> Unit,
  onComplete: (
    name: String,
    heightCm: Double,
    weightKg: Double,
    age: Int,
    gender: Gender,
    activityLevel: ActivityLevel,
    weeklyPace: WeeklyPace,
    cheatBonusCalories: Int,
    cheatDays: Set<Int>,
  ) -> Unit,
) {
  val haptics = LocalHaptics.current
  var step by remember { mutableIntStateOf(0) }

  // Step 1 state
  var name by remember { mutableStateOf("") }
  var heightText by remember { mutableStateOf("175") }
  var weightText by remember { mutableStateOf("78") }
  var ageText by remember { mutableStateOf("27") }
  var gender by remember { mutableStateOf(Gender.MALE) }

  // Step 2 state
  var activityLevel by remember { mutableStateOf(ActivityLevel.MODERATELY_ACTIVE) }
  var weeklyPace by remember { mutableStateOf(WeeklyPace.LOSE_0_5) }

  // Step 3 state
  var cheatDays by remember { mutableStateOf(setOf(5)) } // Saturday default
  var cheatBonus by remember { mutableIntStateOf(450) }

  // Step 4 state
  var isTestingAi by remember { mutableStateOf(false) }
  var aiTestPassed by remember { mutableStateOf<Boolean?>(null) }
  var aiFeedback by remember { mutableStateOf<String?>(null) }

  val heightCm = heightText.toDoubleOrNull()?.coerceIn(100.0, 240.0) ?: 175.0
  val weightKg = weightText.toDoubleOrNull()?.coerceIn(25.0, 250.0) ?: 78.0
  val age = ageText.toIntOrNull()?.coerceIn(13, 100) ?: 27
  val bmiInfo = remember(weightKg, heightCm) { NutritionCalculator.calculateBmi(weightKg, heightCm) }
  val targets = remember(weightKg, heightCm, age, gender, activityLevel, weeklyPace) {
    NutritionCalculator.calculateTargets(weightKg, heightCm, age, gender, activityLevel, weeklyPace)
  }
  val schedule = remember(targets, cheatDays, cheatBonus) {
    NutritionCalculator.buildWeeklySchedule(targets, cheatDays, cheatBonus)
  }

  val progress by animateFloatAsState(
    targetValue = (step + 1) / 4f,
    animationSpec = tween(350),
    label = "onboarding_progress",
  )

  val fieldColors = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = MacroTheme.colors.inputBorder,
    focusedContainerColor = MacroTheme.colors.inputBg,
    unfocusedContainerColor = MacroTheme.colors.inputBg,
    focusedLabelColor = MaterialTheme.colorScheme.primary,
    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    focusedTextColor = MaterialTheme.colorScheme.onBackground,
    unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
  )

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .statusBarsPadding()
      .navigationBarsPadding()
      .padding(horizontal = 20.dp),
  ) {
    // Top bar with logo + step counter
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(top = 12.dp, bottom = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        if (step > 0) {
          IconButton(
            onClick = {
              haptics.tick()
              step--
            },
            modifier = Modifier.testTag("onboarding_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Back",
              tint = MaterialTheme.colorScheme.onBackground,
            )
          }
        } else {
          Box(
            modifier = Modifier
              .size(34.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.onBackground),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.NearMe,
              contentDescription = "MacroLens",
              tint = MaterialTheme.colorScheme.background,
              modifier = Modifier.size(19.dp),
            )
          }
          Spacer(modifier = Modifier.width(12.dp))
        }
        Text(
          text = "MacroLens Setup",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
      }
      Text(
        text = "Step ${step + 1} of 4",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    LinearProgressIndicator(
      progress = { progress },
      modifier = Modifier
        .fillMaxWidth()
        .height(6.dp)
        .clip(RoundedCornerShape(3.dp)),
      color = MaterialTheme.colorScheme.primary,
      trackColor = MacroTheme.colors.inputBg,
    )

    Spacer(modifier = Modifier.height(18.dp))

    // Animated Step Content
    AnimatedContent(
      targetState = step,
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth(),
      transitionSpec = {
        val dir = if (targetState > initialState) 1 else -1
        (slideInHorizontally(tween(280)) { dir * it / 4 } + fadeIn(tween(220))) togetherWith
          (slideOutHorizontally(tween(220)) { -dir * it / 4 } + fadeOut(tween(180)))
      },
      label = "onboarding_steps",
    ) { currentStep ->
      Column(
        modifier = Modifier
          .fillMaxSize()
          .verticalScroll(rememberScrollState()),
      ) {
        when (currentStep) {
          0 -> {
            Text(
              text = "Profile & BMI",
              style = MaterialTheme.typography.headlineLarge,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = "Stored 100% locally on your device. No account or cloud required.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(20.dp))

            OutlinedTextField(
              value = name,
              onValueChange = { name = it },
              label = { Text("Your name") },
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
              colors = fieldColors,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_name_input"),
            )
            Spacer(modifier = Modifier.height(14.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
              OutlinedTextField(
                value = heightText,
                onValueChange = { heightText = it.filter { c -> c.isDigit() || c == '.' } },
                label = { Text("Height (cm)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier
                  .weight(1f)
                  .testTag("onboarding_height_input"),
              )
              OutlinedTextField(
                value = weightText,
                onValueChange = { weightText = it.filter { c -> c.isDigit() || c == '.' } },
                label = { Text("Weight (kg)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier
                  .weight(1f)
                  .testTag("onboarding_weight_input"),
              )
            }
            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
              value = ageText,
              onValueChange = { ageText = it.filter { c -> c.isDigit() }.take(3) },
              label = { Text("Age (years)") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
              colors = fieldColors,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_age_input"),
            )

            Spacer(modifier = Modifier.height(16.dp))
            Text(
              text = "Gender",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
              Gender.entries.forEach { option ->
                val selected = gender == option
                Surface(
                  modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(
                      width = 1.dp,
                      color = if (selected) MaterialTheme.colorScheme.primary else MacroTheme.colors.inputBorder,
                      shape = RoundedCornerShape(14.dp),
                    )
                    .clickable {
                      haptics.tick()
                      gender = option
                    },
                  color = if (selected) MaterialTheme.colorScheme.primaryContainer else MacroTheme.colors.inputBg,
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Text(
                      text = option.label,
                      style = MaterialTheme.typography.labelLarge,
                      color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                    )
                  }
                }
              }
            }

            Spacer(modifier = Modifier.height(20.dp))
            Surface(
              shape = RoundedCornerShape(22.dp),
              color = MacroTheme.colors.cardBg,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column {
                  Text(
                    text = "Estimated BMI",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Text(
                    text = String.format(Locale.US, "%.1f", bmiInfo.bmi),
                    style = MaterialTheme.typography.headlineLarge.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onBackground,
                  )
                }
                val badgeColor = when (bmiInfo.category) {
                  "Normal" -> MacroTheme.colors.carbs
                  "Underweight" -> MacroTheme.colors.water
                  "Overweight" -> MacroTheme.colors.fats
                  else -> MacroTheme.colors.protein
                }
                Surface(
                  shape = RoundedCornerShape(50),
                  color = badgeColor.copy(alpha = 0.16f),
                ) {
                  Text(
                    text = bmiInfo.category,
                    style = MaterialTheme.typography.labelLarge,
                    color = badgeColor,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                  )
                }
              }
            }
          }

          1 -> {
            Text(
              text = "Activity & goal",
              style = MaterialTheme.typography.headlineLarge,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = "Choose your typical daily movement and target pace.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(16.dp))

            ActivityLevel.entries.forEach { level ->
              val selected = activityLevel == level
              Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MacroTheme.colors.cardBg,
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(bottom = 10.dp)
                  .clip(RoundedCornerShape(18.dp))
                  .border(
                    width = 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MacroTheme.colors.divider,
                    shape = RoundedCornerShape(18.dp),
                  )
                  .clickable {
                    haptics.tick()
                    activityLevel = level
                  },
              ) {
                Column(modifier = Modifier.padding(14.dp)) {
                  Text(
                    text = level.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                  )
                  Spacer(modifier = Modifier.height(3.dp))
                  Text(
                    text = level.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = "Weekly target",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(10.dp))

            val paceOptions = listOf(
              WeeklyPace.LOSE_1_0,
              WeeklyPace.LOSE_0_75,
              WeeklyPace.LOSE_0_5,
              WeeklyPace.MAINTAIN,
              WeeklyPace.GAIN_0_25,
              WeeklyPace.GAIN_0_5,
            )
            paceOptions.chunked(2).forEach { rowItems ->
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                rowItems.forEach { pace ->
                  val selected = weeklyPace == pace
                  Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary else MacroTheme.colors.inputBg,
                    modifier = Modifier
                      .weight(1f)
                      .height(48.dp)
                      .clip(RoundedCornerShape(14.dp))
                      .clickable {
                        haptics.tick()
                        weeklyPace = pace
                      },
                  ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                      Text(
                        text = pace.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                          fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                      )
                    }
                  }
                }
              }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Surface(
              shape = RoundedCornerShape(22.dp),
              color = MacroTheme.colors.cardBg,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(16.dp)) {
                Text(
                  text = "Computed base daily target",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                  text = "${targets.calories} kcal / day",
                  style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                  color = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text("Protein: ${targets.proteinGrams}g", color = MacroTheme.colors.protein, style = MaterialTheme.typography.labelMedium)
                  Text("Carbs: ${targets.carbsGrams}g", color = MacroTheme.colors.carbs, style = MaterialTheme.typography.labelMedium)
                  Text("Fats: ${targets.fatsGrams}g", color = MacroTheme.colors.fats, style = MaterialTheme.typography.labelMedium)
                }
              }
            }
          }

          2 -> {
            Text(
              text = "Weekly calorie split",
              style = MaterialTheme.typography.headlineLarge,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = "Plan 1 or 2 flexible cheat meals/days. Remaining days auto-adjust so your weekly calorie goal stays exact.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(20.dp))
            Surface(
              shape = RoundedCornerShape(24.dp),
              color = MacroTheme.colors.cardBg,
              modifier = Modifier.fillMaxWidth(),
            ) {
              WeeklySplitEditor(
                schedule = schedule,
                cheatBonusCalories = cheatBonus,
                onToggleCheatDay = { idx ->
                  cheatDays = when {
                    idx in cheatDays -> cheatDays - idx
                    cheatDays.size >= 2 -> (cheatDays.drop(1) + idx).toSet()
                    else -> cheatDays + idx
                  }
                },
                onBonusChange = { cheatBonus = it },
                modifier = Modifier.padding(18.dp),
              )
            }
          }

          3 -> {
            Text(
              text = "Gemini AI ready",
              style = MaterialTheme.typography.headlineLarge,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = "Powered by Firebase AI Logic with App Check — no API key needed. Your profile, food logs, weights, photos, and schedules stay 100% locally on your device.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(20.dp))

            Surface(
              shape = RoundedCornerShape(22.dp),
              color = MacroTheme.colors.cardBg,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Box(
                    modifier = Modifier
                      .size(40.dp)
                      .clip(CircleShape)
                      .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      imageVector = Icons.Filled.AutoAwesome,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(22.dp),
                    )
                  }
                  Spacer(modifier = Modifier.width(12.dp))
                  Column {
                    Text(
                      text = "Automatic Gemini access",
                      style = MaterialTheme.typography.titleMedium,
                      color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                      text = "Secured via Firebase App Check",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }

                listOf(
                  "Live camera video food scanning",
                  "Meal photo & gallery analysis",
                  "Natural Indian meal text parsing",
                  "AI Progress Coach & barcode fallback",
                ).forEach { feature ->
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                      imageVector = Icons.Filled.CheckCircle,
                      contentDescription = null,
                      tint = MacroTheme.colors.carbs,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                      text = feature,
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onBackground,
                    )
                  }
                }

                Spacer(modifier = Modifier.height(4.dp))

                OutlinedButton(
                  onClick = {
                    haptics.click()
                    isTestingAi = true
                    aiFeedback = null
                    onTestAiConnection { ok, msg ->
                      isTestingAi = false
                      aiTestPassed = ok
                      aiFeedback = msg
                      if (ok) haptics.confirm() else haptics.reject()
                    }
                  },
                  enabled = !isTestingAi,
                  shape = RoundedCornerShape(50),
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("onboarding_test_ai_button"),
                ) {
                  if (isTestingAi) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Testing connection…")
                  } else {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Test AI connection")
                  }
                }

                if (aiFeedback != null) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    val ok = aiTestPassed == true
                    Icon(
                      imageVector = if (ok) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                      contentDescription = null,
                      tint = if (ok) MacroTheme.colors.success else MacroTheme.colors.danger,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                      text = aiFeedback.orEmpty(),
                      style = MaterialTheme.typography.bodySmall,
                      color = if (ok) MacroTheme.colors.success else MacroTheme.colors.danger,
                    )
                  }
                }
              }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Filled.Shield,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Offline logging works anytime with the built-in 60+ Indian food library.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
        Spacer(modifier = Modifier.height(24.dp))
      }
    }

    // Bottom Navigation CTA
    val nextInteraction = remember { MutableInteractionSource() }
    Column(modifier = Modifier.padding(bottom = 16.dp, top = 8.dp)) {
      Button(
        onClick = {
          haptics.confirm()
          if (step < 3) {
            step++
          } else {
            onComplete(
              name.ifBlank { "Friend" },
              heightCm,
              weightKg,
              age,
              gender,
              activityLevel,
              weeklyPace,
              cheatBonus,
              cheatDays,
            )
          }
        },
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
        interactionSource = nextInteraction,
        modifier = Modifier
          .fillMaxWidth()
          .height(54.dp)
          .pressScale(nextInteraction)
          .testTag("onboarding_continue_button"),
      ) {
        Text(
          text = if (step < 3) "Continue" else "Start MacroLens",
          style = MaterialTheme.typography.titleMedium,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowForward,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}
