package com.example.domain

import com.example.data.local.DayScheduleEntity
import kotlin.math.max
import kotlin.math.roundToInt

object NutritionCalculator {
  const val SAFE_MIN_DAILY_CALORIES = 1200

  fun calculateBmi(weightKg: Double, heightCm: Double): BmiInfo {
    if (heightCm <= 0.0 || weightKg <= 0.0) {
      return BmiInfo(0.0, "Unknown")
    }
    val heightM = heightCm / 100.0
    val bmi = weightKg / (heightM * heightM)
    val category = when {
      bmi < 18.5 -> "Underweight"
      bmi < 25.0 -> "Normal"
      bmi < 30.0 -> "Overweight"
      else -> "Obese"
    }
    return BmiInfo(bmi = (bmi * 10).roundToInt() / 10.0, category = category)
  }

  fun calculateBmr(
    weightKg: Double,
    heightCm: Double,
    age: Int,
    gender: Gender,
  ): Double {
    val base = (10.0 * weightKg) + (6.25 * heightCm) - (5.0 * age)
    return when (gender) {
      Gender.MALE -> base + 5.0
      Gender.FEMALE -> base - 161.0
      Gender.OTHER -> base - 78.0
    }
  }

  fun calculateTargets(
    weightKg: Double,
    heightCm: Double,
    age: Int,
    gender: Gender,
    activityLevel: ActivityLevel,
    weeklyPace: WeeklyPace,
  ): MacroTargets {
    val bmr = calculateBmr(weightKg, heightCm, age, gender)
    val tdee = bmr * activityLevel.multiplier
    val rawCalories = (tdee + weeklyPace.dailyCalorieDelta).roundToInt()
    val minFloor = if (gender == Gender.FEMALE) 1200 else 1350
    val calories = max(minFloor, rawCalories)

    // Balanced macro split prioritizing high protein for body recomposition
    val proteinPerKg = when (weeklyPace.goalType) {
      GoalType.LOSE -> 1.8
      GoalType.MAINTAIN -> 1.6
      GoalType.GAIN -> 1.7
    }
    val proteinGrams = max(70, (weightKg * proteinPerKg).roundToInt().coerceAtMost((calories * 0.36 / 4).roundToInt()))
    val fatsGrams = max(40, ((calories * 0.27) / 9.0).roundToInt())
    val remainingForCarbs = max(60, calories - (proteinGrams * 4) - (fatsGrams * 9))
    val carbsGrams = (remainingForCarbs / 4.0).roundToInt()

    return MacroTargets(
      calories = calories,
      proteinGrams = proteinGrams,
      carbsGrams = carbsGrams,
      fatsGrams = fatsGrams,
    )
  }

  /**
   * Computes Monday–Sunday calorie & macro schedules where selecting 1 or 2 cheat days
   * boosts those days by [cheatBonusCalories] and evenly reduces the remaining days so
   * the weekly calorie budget stays intact (with a safe floor warning).
   */
  fun buildWeeklySchedule(
    baseTargets: MacroTargets,
    cheatDayIndices: Set<Int>,
    cheatBonusCalories: Int,
  ): List<DayScheduleEntity> {
    val validCheatDays = cheatDayIndices.filter { it in 0..6 }.toSet()
    val weeklyBudget = baseTargets.calories * 7
    val clampedBonus = cheatBonusCalories.coerceIn(0, 1200)
    val normalDaysCount = (7 - validCheatDays.size).coerceAtLeast(1)
    val totalBonus = validCheatDays.size * clampedBonus

    val rawNormalTarget = if (validCheatDays.isEmpty() || clampedBonus == 0) {
      baseTargets.calories
    } else {
      baseTargets.calories - (totalBonus / normalDaysCount)
    }
    val normalTarget = max(SAFE_MIN_DAILY_CALORIES, rawNormalTarget)
    val effectiveBonus = if (validCheatDays.isEmpty()) {
      0
    } else {
      ((weeklyBudget - normalTarget * normalDaysCount) / validCheatDays.size).coerceAtLeast(0)
    }
    val cheatTarget = baseTargets.calories + effectiveBonus

    return (0..6).map { dayIdx ->
      val isCheat = dayIdx in validCheatDays && clampedBonus > 0
      val dayCalories = if (isCheat) cheatTarget else normalTarget
      val ratio = dayCalories.toDouble() / baseTargets.calories.coerceAtLeast(1)
      DayScheduleEntity(
        dayOfWeek = dayIdx,
        dayName = DateUtils.dayFullNames[dayIdx],
        targetCalories = dayCalories,
        proteinGrams = baseTargets.proteinGrams,
        fatsGrams = (baseTargets.fatsGrams * (0.65 + 0.35 * ratio)).roundToInt().coerceAtLeast(35),
        carbsGrams = max(
          40,
          ((dayCalories - baseTargets.proteinGrams * 4 -
            ((baseTargets.fatsGrams * (0.65 + 0.35 * ratio)).roundToInt().coerceAtLeast(35) * 9)) / 4.0).roundToInt(),
        ),
        isCheatDay = isCheat,
        cheatBonusCalories = if (isCheat) effectiveBonus else 0,
      )
    }
  }

  /**
   * Rebalances the current week when the user toggles today as a cheat day mid-week.
   * Only future/remaining non-cheat days (or all other non-cheat days if today is Sunday)
   * share the reduction so the total weekly budget stays preserved.
   */
  fun toggleCheatDayAndRebalance(
    currentSchedule: List<DayScheduleEntity>,
    baseTargets: MacroTargets,
    dayIndex: Int,
    bonusCalories: Int,
    rebalanceFutureOnly: Boolean,
  ): List<DayScheduleEntity> {
    val existing = currentSchedule.sortedBy { it.dayOfWeek }
    if (existing.size != 7) {
      return buildWeeklySchedule(baseTargets, setOf(dayIndex), bonusCalories)
    }
    val targetDay = existing[dayIndex]
    val newCheatSet = existing.filter { it.isCheatDay }.map { it.dayOfWeek }.toMutableSet()
    if (targetDay.isCheatDay) {
      newCheatSet.remove(dayIndex)
    } else {
      newCheatSet.add(dayIndex)
    }
    if (!rebalanceFutureOnly) {
      return buildWeeklySchedule(baseTargets, newCheatSet, bonusCalories)
    }

    // Distribute change across remaining days of the week starting after today
    val remainingNormalDays = (dayIndex + 1..6).filter { it !in newCheatSet }
    return if (remainingNormalDays.isEmpty()) {
      buildWeeklySchedule(baseTargets, newCheatSet, bonusCalories)
    } else {
      val weeklyBudget = baseTargets.calories * 7
      val fixedDaysSum = (0 until dayIndex).sumOf { existing[it].targetCalories }
      val newDayCalories = if (dayIndex in newCheatSet) {
        baseTargets.calories + bonusCalories
      } else {
        baseTargets.calories
      }
      val otherFutureCheatDays = (dayIndex + 1..6).filter { it in newCheatSet }
      val otherFutureCheatSum = otherFutureCheatDays.sumOf { baseTargets.calories + bonusCalories }
      val poolForNormal = weeklyBudget - fixedDaysSum - newDayCalories - otherFutureCheatSum
      val eachNormal = max(SAFE_MIN_DAILY_CALORIES, poolForNormal / remainingNormalDays.size)
      existing.map { entry ->
        when {
          entry.dayOfWeek < dayIndex -> entry
          entry.dayOfWeek == dayIndex -> {
            val isCheat = dayIndex in newCheatSet
            recomputeMacros(entry.copy(isCheatDay = isCheat, cheatBonusCalories = if (isCheat) bonusCalories else 0), newDayCalories, baseTargets)
          }
          entry.dayOfWeek in newCheatSet -> {
            recomputeMacros(entry.copy(isCheatDay = true, cheatBonusCalories = bonusCalories), baseTargets.calories + bonusCalories, baseTargets)
          }
          else -> {
            recomputeMacros(entry.copy(isCheatDay = false, cheatBonusCalories = 0), eachNormal, baseTargets)
          }
        }
      }
    }
  }

  private fun recomputeMacros(
    entity: DayScheduleEntity,
    calories: Int,
    baseTargets: MacroTargets,
  ): DayScheduleEntity {
    val ratio = calories.toDouble() / baseTargets.calories.coerceAtLeast(1)
    val fats = (baseTargets.fatsGrams * (0.65 + 0.35 * ratio)).roundToInt().coerceAtLeast(35)
    val carbs = max(40, ((calories - baseTargets.proteinGrams * 4 - fats * 9) / 4.0).roundToInt())
    return entity.copy(
      targetCalories = calories,
      proteinGrams = baseTargets.proteinGrams,
      fatsGrams = fats,
      carbsGrams = carbs,
    )
  }
}
