package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.AppPreferences
import com.example.data.local.UserProfileEntity
import com.example.domain.AccentTheme
import com.example.domain.AiConnectionStatus
import com.example.domain.AiModelOption
import com.example.domain.DateUtils
import com.example.domain.Gender
import com.example.domain.NutritionCalculator
import com.example.domain.WeightUnit
import com.example.ui.components.LocalHaptics
import com.example.ui.theme.AiBannerIcon
import com.example.ui.theme.MacroTheme
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(
  preferences: AppPreferences,
  profile: UserProfileEntity?,
  aiStatus: AiConnectionStatus,
  onBack: () -> Unit,
  onTestAiConnection: (AiModelOption, (Boolean, String) -> Unit) -> Unit,
  onDefaultModelChange: (AiModelOption) -> Unit,
  onVideoModelChange: (AiModelOption) -> Unit,
  onSearchGroundingToggle: (Boolean) -> Unit,
  onLiveIntervalChange: (Int) -> Unit,
  onUpdateProfile: (String, Int, Double, Gender) -> Unit,
  onAccentThemeChange: (AccentTheme) -> Unit,
  onWeightUnitChange: (WeightUnit) -> Unit,
  onHapticsToggle: (Boolean) -> Unit,
  onRebalanceRuleToggle: (Boolean) -> Unit,
  onExportBackup: suspend () -> String,
  onImportBackup: (String) -> Unit,
  onResetAllData: () -> Unit,
) {
  BackHandler { onBack() }
  val haptics = LocalHaptics.current
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var expandedSection by remember { mutableStateOf<String?>(null) }
  var showResetConfirm by remember { mutableStateOf(false) }

  // SAF Export Launcher
  val exportLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.CreateDocument("application/json"),
  ) { uri: Uri? ->
    if (uri != null) {
      scope.launch {
        val json = onExportBackup()
        withContext(Dispatchers.IO) {
          context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
        }
        haptics.confirm()
      }
    }
  }

  // SAF Import Launcher
  val importLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.OpenDocument(),
  ) { uri: Uri? ->
    if (uri != null) {
      scope.launch {
        val raw = withContext(Dispatchers.IO) {
          context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }
        if (!raw.isNullOrBlank()) {
          haptics.confirm()
          onImportBackup(raw)
        }
      }
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    // Top App Bar matching Screenshot 7
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(
        onClick = {
          haptics.tick()
          onBack()
        },
        modifier = Modifier.testTag("settings_back_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowBack,
          contentDescription = "Back",
          tint = MaterialTheme.colorScheme.onBackground,
        )
      }
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = "Settings",
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onBackground,
      )
    }

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Top Status Banner (Screenshot 7: "AI online / Using gemini")
      item {
        val isOnline = aiStatus == AiConnectionStatus.ONLINE
        Surface(
          shape = RoundedCornerShape(22.dp),
          color = if (isOnline) MacroTheme.colors.aiBanner else MacroTheme.colors.danger.copy(alpha = 0.16f),
          modifier = Modifier
            .fillMaxWidth()
            .clickable { expandedSection = "ai" },
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = if (isOnline) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
              contentDescription = null,
              tint = if (isOnline) AiBannerIcon else MacroTheme.colors.danger,
              modifier = Modifier.size(26.dp),
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column {
              Text(
                text = if (isOnline) "AI online" else aiStatus.label,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
              )
              Text(
                text = if (isOnline) "Using ${preferences.defaultModel.modelId} · Firebase AI Logic" else "Tap AI Provider to test your connection",
                style = MaterialTheme.typography.bodySmall,
                color = if (isOnline) AiBannerIcon.copy(alpha = 0.85f) else MacroTheme.colors.danger,
              )
            }
          }
        }
      }

      // 1. AI Provider Accordion
      item {
        AccordionCard(
          title = "AI Provider",
          expanded = expandedSection == "ai",
          onToggle = {
            haptics.tick()
            expandedSection = if (expandedSection == "ai") null else "ai"
          },
        ) {
          var testing by remember { mutableStateOf(false) }
          var testPassed by remember { mutableStateOf<Boolean?>(null) }
          var feedback by remember { mutableStateOf<String?>(null) }

          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
              text = "Powered by Firebase AI Logic with App Check — no API key needed. User logs, photos, and settings stay strictly local on your device.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
              onClick = {
                haptics.click()
                testing = true
                feedback = null
                onTestAiConnection(preferences.defaultModel) { ok, msg ->
                  testing = false
                  testPassed = ok
                  feedback = msg
                  if (ok) haptics.confirm() else haptics.reject()
                }
              },
              enabled = !testing,
              shape = RoundedCornerShape(50),
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("settings_test_ai_button"),
            ) {
              if (testing) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Testing connection…")
              } else {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Test AI connection")
              }
            }
            if (feedback != null) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                val ok = testPassed == true
                Icon(
                  imageVector = if (ok) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                  contentDescription = null,
                  tint = if (ok) MacroTheme.colors.success else MacroTheme.colors.danger,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  feedback.orEmpty(),
                  style = MaterialTheme.typography.bodySmall,
                  color = if (ok) MacroTheme.colors.success else MacroTheme.colors.danger,
                )
              }
            }

            Text("Default food & coach model", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            listOf(AiModelOption.HYDROGEN, AiModelOption.FLASH_LITE, AiModelOption.FLASH_38).forEach { model ->
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .clickable {
                    haptics.tick()
                    onDefaultModelChange(model)
                  }
                  .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                RadioButton(selected = preferences.defaultModel == model, onClick = { haptics.tick(); onDefaultModelChange(model) })
                Column {
                  Text(model.label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                  Text(model.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
              }
            }

            Text("Live video streaming model", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            listOf(AiModelOption.FLASH_LITE, AiModelOption.HYDROGEN, AiModelOption.FLASH_38).forEach { model ->
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .clickable {
                    haptics.tick()
                    onVideoModelChange(model)
                  }
                  .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                RadioButton(selected = preferences.videoModel == model, onClick = { haptics.tick(); onVideoModelChange(model) })
                Column {
                  Text(model.label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                  Text(model.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
              }
            }

            Column {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Live video frame interval", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                Text("${String.format(Locale.US, "%.1f", preferences.liveVideoIntervalMs / 1000f)}s", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
              }
              Slider(
                value = preferences.liveVideoIntervalMs.toFloat(),
                onValueChange = { onLiveIntervalChange((it.toInt() / 500) * 500) },
                valueRange = 1500f..5000f,
              )
            }
          }
        }
      }

      // 2. Profile Accordion
      item {
        AccordionCard(
          title = "Profile",
          expanded = expandedSection == "profile",
          onToggle = {
            haptics.tick()
            expandedSection = if (expandedSection == "profile") null else "profile"
          },
        ) {
          var name by remember(profile?.name) { mutableStateOf(profile?.name.orEmpty()) }
          var age by remember(profile?.age) { mutableStateOf((profile?.age ?: 27).toString()) }
          var height by remember(profile?.heightCm) { mutableStateOf((profile?.heightCm ?: 175.0).toInt().toString()) }
          val bmi = NutritionCalculator.calculateBmi(profile?.currentWeightKg ?: 75.0, height.toDoubleOrNull() ?: 175.0)
          val gender = Gender.entries.firstOrNull { it.name == profile?.gender } ?: Gender.MALE

          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              OutlinedTextField(value = age, onValueChange = { age = it.filter(Char::isDigit) }, label = { Text("Age") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f))
              OutlinedTextField(value = height, onValueChange = { height = it.filter(Char::isDigit) }, label = { Text("Height (cm)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f))
            }
            Text("Current BMI: ${String.format(Locale.US, "%.1f", bmi.bmi)} (${bmi.category})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            Button(
              onClick = {
                haptics.confirm()
                onUpdateProfile(name, age.toIntOrNull() ?: 27, height.toDoubleOrNull() ?: 175.0, gender)
              },
              shape = RoundedCornerShape(50),
              modifier = Modifier.fillMaxWidth().height(48.dp),
            ) { Text("Save profile") }
          }
        }
      }

      // 3. Themes Accordion
      item {
        AccordionCard(
          title = "Themes",
          expanded = expandedSection == "themes",
          onToggle = {
            haptics.tick()
            expandedSection = if (expandedSection == "themes") null else "themes"
          },
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Dark Material 3 base with customizable accent.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            AccentTheme.entries.forEach { option ->
              val selected = preferences.accentTheme == option
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .clickable {
                    haptics.tick()
                    onAccentThemeChange(option)
                  }
                  .padding(vertical = 6.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Box(
                    modifier = Modifier
                      .size(22.dp)
                      .clip(CircleShape)
                      .background(Color(option.primaryHex)),
                  )
                  Spacer(modifier = Modifier.width(12.dp))
                  Text(option.label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                }
                RadioButton(selected = selected, onClick = { haptics.tick(); onAccentThemeChange(option) })
              }
            }
          }
        }
      }

      // 4. Preferences Accordion
      item {
        AccordionCard(
          title = "Preferences",
          expanded = expandedSection == "prefs",
          onToggle = {
            haptics.tick()
            expandedSection = if (expandedSection == "prefs") null else "prefs"
          },
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Column(modifier = Modifier.weight(1f)) {
                Text("Haptic feedback", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                Text("Tactile response on tabs, buttons & logs", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              Switch(checked = preferences.hapticsEnabled, onCheckedChange = { onHapticsToggle(it) })
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Column(modifier = Modifier.weight(1f)) {
                Text("Rebalance future days only", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                Text("Mid-week cheat days adjust remaining days only", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              Switch(checked = preferences.rebalanceFutureOnly, onCheckedChange = { haptics.tick(); onRebalanceRuleToggle(it) })
            }
            Text("Weight unit", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              WeightUnit.entries.forEach { unit ->
                OutlinedButton(
                  onClick = { haptics.tick(); onWeightUnitChange(unit) },
                  shape = RoundedCornerShape(50),
                  modifier = Modifier.weight(1f),
                ) {
                  Text(
                    text = unit.suffix.uppercase(),
                    color = if (preferences.weightUnit == unit) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (preferences.weightUnit == unit) FontWeight.Bold else FontWeight.Normal,
                  )
                }
              }
            }
          }
        }
      }

      // 5. Integrations Accordion (Screenshot 7 info icon)
      item {
        AccordionCard(
          title = "Integrations",
          showInfoIcon = true,
          expanded = expandedSection == "integrations",
          onToggle = {
            haptics.tick()
            expandedSection = if (expandedSection == "integrations") null else "integrations"
          },
        ) {
          Text(
            text = "MacroLens is strictly local-first with zero cloud sync. Daily steps (7,000–10,000 steps/day presets) and workouts can be logged directly from the + Log sheet. Health Connect integration can be added without uploading data to any server.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // 6. Backup Accordion (Screenshot 7 info icon)
      item {
        AccordionCard(
          title = "Backup",
          showInfoIcon = true,
          expanded = expandedSection == "backup",
          onToggle = {
            haptics.tick()
            expandedSection = if (expandedSection == "backup") null else "backup"
          },
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              text = "Export or restore your local profile, food logs, workouts, weight history, saved meals/foods, and weekly cheat schedule as JSON. Everything stays strictly on your device.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
              onClick = {
                haptics.click()
                exportLauncher.launch("macrolens_backup_${DateUtils.todayIso()}.json")
              },
              shape = RoundedCornerShape(50),
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("export_backup_button"),
            ) {
              Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text("Export local JSON backup")
            }
            OutlinedButton(
              onClick = {
                haptics.click()
                importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
              },
              shape = RoundedCornerShape(50),
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("import_backup_button"),
            ) {
              Icon(Icons.Filled.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text("Import JSON backup")
            }
            TextButton(
              onClick = { showResetConfirm = true },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text("Reset all local data", color = MacroTheme.colors.danger)
            }
          }
        }
      }

      // 7. Updates & support Accordion
      item {
        AccordionCard(
          title = "Updates & support",
          expanded = expandedSection == "support",
          onToggle = {
            haptics.tick()
            expandedSection = if (expandedSection == "support") null else "support"
          },
        ) {
          Text(
            text = "Meal analysis, live video scanning, and Progress Coach run via Gemini on Firebase AI Logic with App Check. For offline use, browse the 60+ curated Indian foods inside Saved food.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // 8. About Accordion (Screenshot 7 info icon)
      item {
        AccordionCard(
          title = "About",
          showInfoIcon = true,
          expanded = expandedSection == "about",
          onToggle = {
            haptics.tick()
            expandedSection = if (expandedSection == "about") null else "about"
          },
        ) {
          Text(
            text = "MacroLens v1.0 · Local-First Calorie & Macro Tracker.\nUser data stored locally via Room Database. AI powered securely by Firebase AI Logic with App Check — no API key or user account required.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }

  if (showResetConfirm) {
    AlertDialog(
      onDismissRequest = { showResetConfirm = false },
      containerColor = MacroTheme.colors.cardBg,
      title = { Text("Reset all local data?", color = MaterialTheme.colorScheme.onBackground) },
      text = {
        Text(
          "This permanently removes your food logs, workouts, weight readings, saved meals, and custom foods from this phone.",
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            haptics.reject()
            showResetConfirm = false
            onResetAllData()
          },
          colors = ButtonDefaults.buttonColors(containerColor = MacroTheme.colors.danger, contentColor = Color.Black),
          shape = RoundedCornerShape(50),
        ) { Text("Reset") }
      },
      dismissButton = {
        TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") }
      },
    )
  }
}

@Composable
private fun AccordionCard(
  title: String,
  showInfoIcon: Boolean = false,
  expanded: Boolean,
  onToggle: () -> Unit,
  content: @Composable () -> Unit,
) {
  val rotation by animateFloatAsState(targetValue = if (expanded) 180f else 0f, label = "chevron_rot")
  Surface(
    shape = RoundedCornerShape(22.dp),
    color = MacroTheme.colors.cardBg,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clickable(onClick = onToggle)
          .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
          color = MaterialTheme.colorScheme.onBackground,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
          if (showInfoIcon) {
            Icon(
              imageVector = Icons.Filled.Info,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onBackground,
              modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(14.dp))
          }
          Icon(
            imageVector = Icons.Filled.ExpandMore,
            contentDescription = if (expanded) "Collapse $title" else "Expand $title",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
              .size(24.dp)
              .rotate(rotation),
          )
        }
      }
      AnimatedVisibility(visible = expanded) {
        Box(modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 20.dp)) {
          content()
        }
      }
    }
  }
}
