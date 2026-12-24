package com.example.domain

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class MainTab(val label: String) {
  PROGRESS("Progress"),
  DASHBOARD("Dashboard"),
  BODY("Body"),
}

enum class Gender(val label: String) {
  MALE("Male"),
  FEMALE("Female"),
  OTHER("Other"),
}

enum class ActivityLevel(
  val title: String,
  val multiplier: Double,
  val description: String,
) {
  SEDENTARY(
    title = "Sedentary / Maintenance",
    multiplier = 1.2,
    description = "1.2× resting needs · Desk job with minimal structured exercise.",
  ),
  LIGHTLY_ACTIVE(
    title = "Lightly active",
    multiplier = 1.375,
    description = "1.375× resting needs · Light exercise or walks 1–3 days/week.",
  ),
  STEPS_7K_10K(
    title = "7,000–10,000 steps/day",
    multiplier = 1.45,
    description = "1.45× resting needs · Consistent daily walking (7,000–10,000 steps/day).",
  ),
  MODERATELY_ACTIVE(
    title = "Moderately active",
    multiplier = 1.55,
    description = "1.55× resting needs · Moderate exercise about 3–5 days/week or an active routine. Include workouts, daily movement, and physical work.",
  ),
  VERY_ACTIVE(
    title = "Very active",
    multiplier = 1.725,
    description = "1.725× resting needs · Hard training 6–7 days/week or physically demanding job.",
  );

  companion object {
    fun fromName(value: String?): ActivityLevel =
      entries.firstOrNull { it.name == value } ?: MODERATELY_ACTIVE
  }
}

enum class GoalType(val label: String) {
  LOSE("Lose weight"),
  MAINTAIN("Maintain weight"),
  GAIN("Gain weight");

  companion object {
    fun fromName(value: String?): GoalType =
      entries.firstOrNull { it.name == value } ?: LOSE
  }
}

enum class WeeklyPace(
  val label: String,
  val deltaKgPerWeek: Double,
  val dailyCalorieDelta: Int,
  val goalType: GoalType,
) {
  LOSE_1_0("Lose 1.0 kg/week", -1.0, -1100, GoalType.LOSE),
  LOSE_0_75("Lose 0.75 kg/week", -0.75, -825, GoalType.LOSE),
  LOSE_0_5("Lose 0.5 kg/week", -0.5, -550, GoalType.LOSE),
  LOSE_0_25("Lose 0.25 kg/week", -0.25, -275, GoalType.LOSE),
  MAINTAIN("Maintain weight", 0.0, 0, GoalType.MAINTAIN),
  GAIN_0_25("Gain 0.25 kg/week", 0.25, 275, GoalType.GAIN),
  GAIN_0_5("Gain 0.5 kg/week", 0.5, 550, GoalType.GAIN);

  companion object {
    fun fromName(value: String?): WeeklyPace =
      entries.firstOrNull { it.name == value } ?: LOSE_0_5
  }
}

enum class MealSlot(val label: String, val sortOrder: Int) {
  BREAKFAST("Breakfast", 0),
  LUNCH("Lunch", 1),
  SNACK("Snack", 2),
  DINNER("Dinner", 3);

  companion object {
    fun fromName(value: String?): MealSlot =
      entries.firstOrNull { it.name == value } ?: LUNCH

    fun inferForCurrentHour(): MealSlot {
      val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
      return when (hour) {
        in 4..10 -> BREAKFAST
        in 11..15 -> LUNCH
        in 16..18 -> SNACK
        else -> DINNER
      }
    }
  }
}

enum class AiModelOption(
  val modelId: String,
  val label: String,
  val subtitle: String,
) {
  HYDROGEN("gemini-4-hydrogen", "gemini-4-hydrogen", "Default · Smart & balanced multimodal"),
  FLASH_LITE("gemini-3.5-flash-lite", "gemini-3.5-flash-lite", "Fastest · Ideal for live camera & quick logs"),
  FLASH_38("gemini-3.8-flash", "gemini-3.8-flash", "High-accuracy multimodal alternative");

  companion object {
    fun fromId(id: String?): AiModelOption =
      entries.firstOrNull { it.modelId == id } ?: HYDROGEN
  }
}

enum class AccentTheme(val label: String, val primaryHex: Long, val fabHex: Long) {
  PERIWINKLE("Periwinkle (Default)", 0xFFB8C8FF, 0xFF1A56DB),
  MINT("Mint Pulse", 0xFF8EF0D6, 0xFF0E9F6E),
  AMBER("Warm Amber", 0xFFFFD580, 0xFFD97706),
  ROSE("Rose Quartz", 0xFFFFB4C8, 0xFFDB2777);

  companion object {
    fun fromName(name: String?): AccentTheme =
      entries.firstOrNull { it.name == name } ?: PERIWINKLE
  }
}

enum class WeightUnit(val label: String, val suffix: String) {
  KG("Kilograms (kg)", "kg"),
  LBS("Pounds (lbs)", "lbs");

  fun formatWeight(kg: Double): String {
    return if (this == KG) {
      String.format(Locale.US, "%.1f kg", kg)
    } else {
      String.format(Locale.US, "%.1f lbs", kg * 2.20462)
    }
  }

  companion object {
    fun fromName(name: String?): WeightUnit =
      entries.firstOrNull { it.name == name } ?: KG
  }
}

enum class AiConnectionStatus(val label: String) {
  ONLINE("AI online"),
  MISSING_KEY("API key not set"),
  INVALID_KEY("Invalid API key"),
  CHECKING("Validating key…"),
  ERROR("Connection issue"),
}

data class AiFoodEstimate(
  val foodName: String,
  val servingDescription: String,
  val calories: Int,
  val proteinGrams: Double,
  val carbsGrams: Double,
  val fatsGrams: Double,
  val notes: String = "",
  val groundingSources: List<String> = emptyList(),
  val localPhotoPath: String? = null,
  val sourceType: String = "ai",
  val confidence: Double = 0.85,
  val detectedIngredients: List<String> = emptyList(),
)

data class LiveVisionIngredient(
  val name: String,
  val portion: String,
  val calories: Int,
  val protein: Double,
  val carbs: Double,
  val fats: Double,
)

data class LiveVisionSnapshot(
  val mealTitle: String,
  val ingredients: List<LiveVisionIngredient>,
  val totalCalories: Int,
  val totalProtein: Double,
  val totalCarbs: Double,
  val totalFats: Double,
  val confidence: Double,
  val notes: String,
  val timestampMs: Long = System.currentTimeMillis(),
)

data class MacroTargets(
  val calories: Int,
  val proteinGrams: Int,
  val carbsGrams: Int,
  val fatsGrams: Int,
)

data class BmiInfo(
  val bmi: Double,
  val category: String,
)

data class DailyChartPoint(
  val date: String,
  val shortLabel: String,
  val eaten: Int,
  val exercise: Int,
  val target: Int,
  val protein: Double,
  val isCheatDay: Boolean,
)

object DateUtils {
  private val isoFormatter: SimpleDateFormat
    get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)

  private val shortDayFormatter: SimpleDateFormat
    get() = SimpleDateFormat("EEE", Locale.US)

  private val shortMonthDayFormatter: SimpleDateFormat
    get() = SimpleDateFormat("MMM d", Locale.US)

  fun todayIso(): String = isoFormatter.format(Date())

  fun daysAgoIso(daysAgo: Int): String {
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
    return isoFormatter.format(cal.time)
  }

  fun dayOfWeekMondayIndex(isoDate: String): Int {
    val parsed = runCatching { isoFormatter.parse(isoDate) }.getOrNull() ?: Date()
    val cal = Calendar.getInstance().apply { time = parsed }
    return when (cal.get(Calendar.DAY_OF_WEEK)) {
      Calendar.MONDAY -> 0
      Calendar.TUESDAY -> 1
      Calendar.WEDNESDAY -> 2
      Calendar.THURSDAY -> 3
      Calendar.FRIDAY -> 4
      Calendar.SATURDAY -> 5
      Calendar.SUNDAY -> 6
      else -> 0
    }
  }

  fun shortLabel(isoDate: String, useDayOfWeek: Boolean): String {
    val parsed = runCatching { isoFormatter.parse(isoDate) }.getOrNull() ?: Date()
    return if (useDayOfWeek) {
      shortDayFormatter.format(parsed)
    } else {
      shortMonthDayFormatter.format(parsed)
    }
  }

  fun currentWeekMondayDates(): List<String> {
    val cal = Calendar.getInstance()
    val offsetFromMonday = when (cal.get(Calendar.DAY_OF_WEEK)) {
      Calendar.MONDAY -> 0
      Calendar.TUESDAY -> -1
      Calendar.WEDNESDAY -> -2
      Calendar.THURSDAY -> -3
      Calendar.FRIDAY -> -4
      Calendar.SATURDAY -> -5
      Calendar.SUNDAY -> -6
      else -> 0
    }
    cal.add(Calendar.DAY_OF_YEAR, offsetFromMonday)
    return (0..6).map { idx ->
      val copy = cal.clone() as Calendar
      copy.add(Calendar.DAY_OF_YEAR, idx)
      isoFormatter.format(copy.time)
    }
  }

  fun dynamicGreeting(name: String): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val salutation = when (hour) {
      in 4..11 -> "Good morning"
      in 12..16 -> "Good afternoon"
      else -> "Good evening"
    }
    val trimmed = name.trim()
    return if (trimmed.isEmpty()) salutation else "$salutation, $trimmed"
  }

  val dayShortNames = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
  val dayFullNames = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
}
