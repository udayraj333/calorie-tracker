package com.example.ui.components

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.FoodLogEntity
import com.example.data.local.SavedFoodEntity
import com.example.data.local.SavedMealEntity
import com.example.domain.AiFoodEstimate
import com.example.domain.MealSlot
import com.example.ui.theme.MacroTheme
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

@Composable
private fun darkFieldColors() = OutlinedTextFieldDefaults.colors(
  focusedBorderColor = MaterialTheme.colorScheme.primary,
  unfocusedBorderColor = MacroTheme.colors.inputBorder,
  focusedContainerColor = MacroTheme.colors.inputBg,
  unfocusedContainerColor = MacroTheme.colors.inputBg,
  focusedLabelColor = MaterialTheme.colorScheme.primary,
  unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
  focusedTextColor = MaterialTheme.colorScheme.onBackground,
  unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodConfirmSheet(
  estimate: AiFoodEstimate?,
  editingLog: FoodLogEntity?,
  onDismiss: () -> Unit,
  onSave: (
    name: String,
    serving: String,
    calories: Int,
    protein: Double,
    carbs: Double,
    fats: Double,
    slot: MealSlot,
    notes: String,
    sourceType: String,
    localPhotoPath: String?,
    groundingSources: List<String>,
    alsoSaveToLibrary: Boolean,
  ) -> Unit,
) {
  val haptics = LocalHaptics.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  val initialName = editingLog?.foodName ?: estimate?.foodName.orEmpty()
  val initialServing = editingLog?.servingDescription ?: estimate?.servingDescription ?: "1 serving"
  val baseCalories = editingLog?.calories ?: estimate?.calories ?: 0
  val baseProtein = editingLog?.proteinGrams ?: estimate?.proteinGrams ?: 0.0
  val baseCarbs = editingLog?.carbsGrams ?: estimate?.carbsGrams ?: 0.0
  val baseFats = editingLog?.fatsGrams ?: estimate?.fatsGrams ?: 0.0

  var name by remember(initialName) { mutableStateOf(initialName) }
  var serving by remember(initialServing) { mutableStateOf(initialServing) }
  var caloriesText by remember(baseCalories) { mutableStateOf(baseCalories.toString()) }
  var proteinText by remember(baseProtein) { mutableStateOf(String.format(Locale.US, "%.1f", baseProtein)) }
  var carbsText by remember(baseCarbs) { mutableStateOf(String.format(Locale.US, "%.1f", baseCarbs)) }
  var fatsText by remember(baseFats) { mutableStateOf(String.format(Locale.US, "%.1f", baseFats)) }
  var notes by remember { mutableStateOf(editingLog?.notes ?: estimate?.notes.orEmpty()) }
  var slot by remember {
    mutableStateOf(editingLog?.let { MealSlot.fromName(it.mealSlot) } ?: MealSlot.inferForCurrentHour())
  }
  var multiplier by remember { mutableFloatStateOf(1f) }
  var saveToLibrary by remember { mutableStateOf(false) }

  val photoPath = editingLog?.localPhotoPath ?: estimate?.localPhotoPath
  val sources = editingLog?.groundingSources?.split(" · ")?.filter { it.isNotBlank() }
    ?: estimate?.groundingSources.orEmpty()

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MacroTheme.colors.cardBg,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .navigationBarsPadding()
        .padding(horizontal = 20.dp)
        .padding(bottom = 20.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = if (editingLog != null) "Edit entry" else "Confirm & log",
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onBackground,
        )
        IconButton(onClick = onDismiss) {
          Icon(Icons.Filled.Close, contentDescription = "Close")
        }
      }

      if (!photoPath.isNullOrBlank() && File(photoPath).exists()) {
        Spacer(modifier = Modifier.height(8.dp))
        AsyncImage(
          model = File(photoPath),
          contentDescription = name,
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .fillMaxWidth()
            .height(150.dp)
            .clip(RoundedCornerShape(18.dp)),
        )
      }

      Spacer(modifier = Modifier.height(12.dp))
      // Meal Slot Chips
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        MealSlot.entries.forEach { option ->
          val selected = slot == option
          Surface(
            shape = RoundedCornerShape(50),
            color = if (selected) MaterialTheme.colorScheme.primary else MacroTheme.colors.inputBg,
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(50))
              .clickable {
                haptics.tick()
                slot = option
              },
          ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
              Text(
                text = option.label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))
      OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        label = { Text("Food name") },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = darkFieldColors(),
        modifier = Modifier.fillMaxWidth(),
      )
      Spacer(modifier = Modifier.height(10.dp))
      OutlinedTextField(
        value = serving,
        onValueChange = { serving = it },
        label = { Text("Serving description") },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = darkFieldColors(),
        modifier = Modifier.fillMaxWidth(),
      )

      // Portion multiplier slider (scales base values smoothly)
      if (editingLog == null) {
        Spacer(modifier = Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text("Portion multiplier", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Text(
            text = "${String.format(Locale.US, "%.2g", multiplier)}×",
            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.primary,
          )
        }
        Slider(
          value = multiplier,
          onValueChange = { raw ->
            val snapped = (raw * 4f).roundToInt() / 4f
            if (snapped != multiplier) {
              haptics.tick()
              multiplier = snapped
              caloriesText = (baseCalories * snapped).roundToInt().toString()
              proteinText = String.format(Locale.US, "%.1f", baseProtein * snapped)
              carbsText = String.format(Locale.US, "%.1f", baseCarbs * snapped)
              fatsText = String.format(Locale.US, "%.1f", baseFats * snapped)
            }
          },
          valueRange = 0.25f..3.0f,
          colors = SliderDefaults.colors(
            thumbColor = MaterialTheme.colorScheme.primary,
            activeTrackColor = MaterialTheme.colorScheme.primary,
            inactiveTrackColor = MacroTheme.colors.inputBg,
          ),
        )
      }

      Spacer(modifier = Modifier.height(8.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = caloriesText,
          onValueChange = { caloriesText = it.filter { c -> c.isDigit() } },
          label = { Text("kcal") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          colors = darkFieldColors(),
          modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
          value = proteinText,
          onValueChange = { proteinText = it.filter { c -> c.isDigit() || c == '.' } },
          label = { Text("Protein (g)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          colors = darkFieldColors(),
          modifier = Modifier.weight(1f),
        )
      }
      Spacer(modifier = Modifier.height(10.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = carbsText,
          onValueChange = { carbsText = it.filter { c -> c.isDigit() || c == '.' } },
          label = { Text("Carbs (g)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          colors = darkFieldColors(),
          modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
          value = fatsText,
          onValueChange = { fatsText = it.filter { c -> c.isDigit() || c == '.' } },
          label = { Text("Fats (g)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          colors = darkFieldColors(),
          modifier = Modifier.weight(1f),
        )
      }

      if (notes.isNotBlank()) {
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("AI notes / prep assumptions") },
          shape = RoundedCornerShape(14.dp),
          colors = darkFieldColors(),
          modifier = Modifier.fillMaxWidth(),
        )
      }

      if (sources.isNotEmpty()) {
        Spacer(modifier = Modifier.height(10.dp))
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          sources.forEach { s ->
            Surface(shape = RoundedCornerShape(50), color = MacroTheme.colors.inputBg) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(Icons.Filled.Public, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text(s, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
              }
            }
          }
        }
      }

      if (editingLog == null) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .clickable { saveToLibrary = !saveToLibrary },
        ) {
          Checkbox(checked = saveToLibrary, onCheckedChange = { saveToLibrary = it })
          Text(
            text = "Also save to my food library",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Spacer(modifier = Modifier.height(12.dp))
      Button(
        onClick = {
          haptics.confirm()
          onSave(
            name.ifBlank { "Meal" },
            serving.ifBlank { "1 serving" },
            caloriesText.toIntOrNull() ?: 0,
            proteinText.toDoubleOrNull() ?: 0.0,
            carbsText.toDoubleOrNull() ?: 0.0,
            fatsText.toDoubleOrNull() ?: 0.0,
            slot,
            notes,
            editingLog?.sourceType ?: estimate?.sourceType ?: "manual",
            photoPath,
            sources,
            saveToLibrary,
          )
        },
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("confirm_save_food_button"),
      ) {
        Text(
          text = if (editingLog != null) "Save changes" else "Add to Today's Log",
          style = MaterialTheme.typography.titleMedium,
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DescribeMealSheet(
  isLoading: Boolean,
  errorMessage: String?,
  onDismiss: () -> Unit,
  onAnalyze: (String) -> Unit,
) {
  val haptics = LocalHaptics.current
  var text by remember { mutableStateOf("") }

  val speechLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.StartActivityForResult(),
  ) { res ->
    if (res.resultCode == Activity.RESULT_OK) {
      val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
      if (!spoken.isNullOrBlank()) {
        text = if (text.isBlank()) spoken else "$text, $spoken"
        haptics.confirm()
      }
    }
  }

  val quickExamples = listOf(
    "2 chapatis with 200g curd and 1 cup coffee with jaggery",
    "1 masala dosa with sambar and coconut chutney",
    "1 bowl dal tadka, 1 cup rice, 150g grilled chicken",
    "Oats with whey, chia seeds, almonds, raisins",
  )

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    containerColor = MacroTheme.colors.cardBg,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 20.dp)
        .padding(bottom = 22.dp),
    ) {
      Text("Describe meal", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onBackground)
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        "Type or speak loosely — Gemini calculates Indian & global cuisine macros with Google Search grounding.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(14.dp))

      OutlinedTextField(
        value = text,
        onValueChange = { text = it },
        label = { Text("What did you eat?") },
        minLines = 3,
        maxLines = 5,
        trailingIcon = {
          IconButton(
            onClick = {
              haptics.click()
              val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your meal")
              }
              runCatching { speechLauncher.launch(intent) }
            },
          ) {
            Icon(Icons.Filled.Mic, contentDescription = "Voice input", tint = MaterialTheme.colorScheme.primary)
          }
        },
        shape = RoundedCornerShape(16.dp),
        colors = darkFieldColors(),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("describe_meal_input"),
      )

      Spacer(modifier = Modifier.height(10.dp))
      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        quickExamples.forEach { sample ->
          Surface(
            shape = RoundedCornerShape(50),
            color = MacroTheme.colors.inputBg,
            modifier = Modifier
              .clip(RoundedCornerShape(50))
              .clickable {
                haptics.tick()
                text = sample
              },
          ) {
            Text(
              text = sample,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            )
          }
        }
      }

      if (errorMessage != null) {
        Spacer(modifier = Modifier.height(10.dp))
        Text(errorMessage, style = MaterialTheme.typography.bodySmall, color = MacroTheme.colors.danger)
      }

      Spacer(modifier = Modifier.height(16.dp))
      Button(
        onClick = {
          haptics.click()
          onAnalyze(text)
        },
        enabled = !isLoading && text.isNotBlank(),
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("describe_analyze_button"),
      ) {
        if (isLoading) {
          CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
          Spacer(modifier = Modifier.width(10.dp))
          Text("Analyzing with Gemini…")
        } else {
          Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("Analyze meal", style = MaterialTheme.typography.titleMedium)
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedMealsSheet(
  meals: List<SavedMealEntity>,
  onDismiss: () -> Unit,
  onSelectMeal: (SavedMealEntity) -> Unit,
) {
  val haptics = LocalHaptics.current
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    containerColor = MacroTheme.colors.cardBg,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(max = 520.dp)
        .navigationBarsPadding()
        .padding(horizontal = 20.dp)
        .padding(bottom = 20.dp),
    ) {
      Text("Saved meals", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onBackground)
      Text("Tap once to log a multi-item favorite meal.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Spacer(modifier = Modifier.height(14.dp))
      LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(meals, key = { it.id }) { meal ->
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = MacroTheme.colors.inputBg,
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(18.dp))
              .clickable {
                haptics.confirm()
                onSelectMeal(meal)
              },
          ) {
            Column(modifier = Modifier.padding(14.dp)) {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(meal.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.weight(1f))
                Text("${meal.totalCalories} kcal", style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"), color = MaterialTheme.colorScheme.primary)
              }
              Spacer(modifier = Modifier.height(4.dp))
              Text(meal.itemsSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = "P ${meal.totalProteinGrams.toInt()}g · C ${meal.totalCarbsGrams.toInt()}g · F ${meal.totalFatsGrams.toInt()}g",
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = MacroTheme.colors.carbs,
              )
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedFoodsSheet(
  foods: List<SavedFoodEntity>,
  favoritesOnlyInitial: Boolean = false,
  onDismiss: () -> Unit,
  onSelectFood: (SavedFoodEntity, MealSlot) -> Unit,
  onToggleFavorite: (SavedFoodEntity) -> Unit,
  onAddCustomFood: (String, String, String, Int, Double, Double, Double) -> Unit,
) {
  val haptics = LocalHaptics.current
  var query by remember { mutableStateOf("") }
  var selectedCategory by remember { mutableStateOf(if (favoritesOnlyInitial) "Favorites" else "All") }
  var selectedSlot by remember { mutableStateOf(MealSlot.inferForCurrentHour()) }
  var showAddCustom by remember { mutableStateOf(false) }

  val categories = remember(foods) {
    listOf("All", "Favorites") + foods.map { it.category }.distinct().sorted()
  }
  val filtered = remember(foods, query, selectedCategory) {
    foods.filter { f ->
      val catMatch = when (selectedCategory) {
        "All" -> true
        "Favorites" -> f.isFavorite
        else -> f.category == selectedCategory
      }
      val qMatch = query.isBlank() || f.name.contains(query, ignoreCase = true) || f.category.contains(query, ignoreCase = true)
      catMatch && qMatch
    }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    containerColor = MacroTheme.colors.cardBg,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(max = 620.dp)
        .navigationBarsPadding()
        .padding(horizontal = 20.dp)
        .padding(bottom = 16.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = if (favoritesOnlyInitial) "Favorites" else "Indian Food Library",
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onBackground,
        )
        OutlinedButton(
          onClick = { showAddCustom = !showAddCustom },
          shape = RoundedCornerShape(50),
        ) {
          Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text(if (showAddCustom) "Cancel" else "Custom")
        }
      }

      if (showAddCustom) {
        Spacer(modifier = Modifier.height(10.dp))
        CustomFoodMiniForm(
          onSave = { n, cat, srv, cal, p, c, f ->
            haptics.confirm()
            onAddCustomFood(n, cat, srv, cal, p, c, f)
            showAddCustom = false
          },
        )
      } else {
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
          value = query,
          onValueChange = { query = it },
          label = { Text("Search chapati, dosa, dal, coffee…") },
          leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          colors = darkFieldColors(),
          modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(10.dp))
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          categories.forEach { cat ->
            val selected = selectedCategory == cat
            Surface(
              shape = RoundedCornerShape(50),
              color = if (selected) MaterialTheme.colorScheme.primary else MacroTheme.colors.inputBg,
              modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable {
                  haptics.tick()
                  selectedCategory = cat
                },
            ) {
              Text(
                text = cat,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))
        LazyColumn(
          modifier = Modifier.weight(1f, fill = false),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(filtered, key = { it.id }) { food ->
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = MacroTheme.colors.inputBg,
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable {
                  haptics.confirm()
                  onSelectFood(food, selectedSlot)
                },
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(food.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  Text(
                    "${food.servingDescription} · ${food.calories} kcal · P ${food.proteinGrams.toInt()}g C ${food.carbsGrams.toInt()}g F ${food.fatsGrams.toInt()}g",
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                IconButton(onClick = {
                  haptics.tick()
                  onToggleFavorite(food)
                }) {
                  Icon(
                    imageVector = if (food.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = "Favorite",
                    tint = if (food.isFavorite) MacroTheme.colors.protein else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }
            }
          }
          if (filtered.isEmpty()) {
            item {
              Text(
                text = "No matching foods found. Tap Custom to add your own.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(20.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CustomFoodMiniForm(
  onSave: (String, String, String, Int, Double, Double, Double) -> Unit,
) {
  var name by remember { mutableStateOf("") }
  var serving by remember { mutableStateOf("1 serving") }
  var kcal by remember { mutableStateOf("") }
  var p by remember { mutableStateOf("") }
  var c by remember { mutableStateOf("") }
  var f by remember { mutableStateOf("") }

  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Food name") }, singleLine = true, shape = RoundedCornerShape(14.dp), colors = darkFieldColors(), modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = serving, onValueChange = { serving = it }, label = { Text("Serving") }, singleLine = true, shape = RoundedCornerShape(14.dp), colors = darkFieldColors(), modifier = Modifier.fillMaxWidth())
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedTextField(value = kcal, onValueChange = { kcal = it.filter(Char::isDigit) }, label = { Text("kcal") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, shape = RoundedCornerShape(14.dp), colors = darkFieldColors(), modifier = Modifier.weight(1f))
      OutlinedTextField(value = p, onValueChange = { p = it.filter { ch -> ch.isDigit() || ch == '.' } }, label = { Text("P (g)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, shape = RoundedCornerShape(14.dp), colors = darkFieldColors(), modifier = Modifier.weight(1f))
      OutlinedTextField(value = c, onValueChange = { c = it.filter { ch -> ch.isDigit() || ch == '.' } }, label = { Text("C (g)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, shape = RoundedCornerShape(14.dp), colors = darkFieldColors(), modifier = Modifier.weight(1f))
      OutlinedTextField(value = f, onValueChange = { f = it.filter { ch -> ch.isDigit() || ch == '.' } }, label = { Text("F (g)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, shape = RoundedCornerShape(14.dp), colors = darkFieldColors(), modifier = Modifier.weight(1f))
    }
    Button(
      onClick = {
        onSave(name, "Custom", serving, kcal.toIntOrNull() ?: 0, p.toDoubleOrNull() ?: 0.0, c.toDoubleOrNull() ?: 0.0, f.toDoubleOrNull() ?: 0.0)
      },
      enabled = name.isNotBlank() && kcal.isNotBlank(),
      shape = RoundedCornerShape(50),
      modifier = Modifier.fillMaxWidth().height(48.dp),
    ) { Text("Save to library") }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutLogSheet(
  onDismiss: () -> Unit,
  onSaveWorkout: (title: String, type: String, durationMin: Int, stepsCount: Int, caloriesBurned: Int) -> Unit,
) {
  val haptics = LocalHaptics.current
  var selectedType by remember { mutableStateOf("Strength") }
  var title by remember { mutableStateOf("Strength Training") }
  var durationText by remember { mutableStateOf("45") }
  var stepsText by remember { mutableStateOf("") }
  var caloriesText by remember { mutableStateOf("260") }

  val presets = listOf(
    Triple("Strength", "Strength Training", "260"),
    Triple("Cardio", "Brisk Walk / Jog", "280"),
    Triple("Steps", "8,500 Daily Steps", "340"),
    Triple("Cycling", "Cycling Session", "320"),
  )

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    containerColor = MacroTheme.colors.cardBg,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 20.dp)
        .padding(bottom = 22.dp),
    ) {
      Text("Log workout or steps", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onBackground)
      Spacer(modifier = Modifier.height(12.dp))

      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        presets.forEach { (type, defaultTitle, defaultBurn) ->
          val selected = selectedType == type
          Surface(
            shape = RoundedCornerShape(50),
            color = if (selected) MaterialTheme.colorScheme.primary else MacroTheme.colors.inputBg,
            modifier = Modifier
              .clip(RoundedCornerShape(50))
              .clickable {
                haptics.tick()
                selectedType = type
                title = defaultTitle
                caloriesText = defaultBurn
                if (type == "Steps") stepsText = "8500"
              },
          ) {
            Text(
              text = type,
              style = MaterialTheme.typography.labelLarge,
              color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))
      OutlinedTextField(
        value = title,
        onValueChange = { title = it },
        label = { Text("Activity title") },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = darkFieldColors(),
        modifier = Modifier.fillMaxWidth(),
      )
      Spacer(modifier = Modifier.height(10.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = durationText,
          onValueChange = { durationText = it.filter(Char::isDigit) },
          label = { Text("Minutes") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          colors = darkFieldColors(),
          modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
          value = stepsText,
          onValueChange = {
            stepsText = it.filter(Char::isDigit)
            val steps = stepsText.toIntOrNull()
            if (selectedType == "Steps" && steps != null) {
              caloriesText = (steps * 0.04).roundToInt().toString()
            }
          },
          label = { Text("Steps (opt)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          colors = darkFieldColors(),
          modifier = Modifier.weight(1f),
        )
      }
      Spacer(modifier = Modifier.height(10.dp))
      OutlinedTextField(
        value = caloriesText,
        onValueChange = { caloriesText = it.filter(Char::isDigit) },
        label = { Text("Calories burned (kcal)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = darkFieldColors(),
        modifier = Modifier.fillMaxWidth(),
      )

      Spacer(modifier = Modifier.height(16.dp))
      Button(
        onClick = {
          haptics.confirm()
          onSaveWorkout(
            title.ifBlank { selectedType },
            selectedType,
            durationText.toIntOrNull() ?: 0,
            stepsText.toIntOrNull() ?: 0,
            caloriesText.toIntOrNull() ?: 0,
          )
        },
        enabled = (caloriesText.toIntOrNull() ?: 0) > 0,
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("save_workout_button"),
      ) {
        Text("Save activity", style = MaterialTheme.typography.titleMedium)
      }
    }
  }
}
