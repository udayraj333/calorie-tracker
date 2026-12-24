package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profile")
data class UserProfileEntity(
  @PrimaryKey val id: Int = 1,
  val name: String = "",
  val heightCm: Double = 175.0,
  val currentWeightKg: Double = 75.0,
  val age: Int = 27,
  val gender: String = "MALE",
  val activityLevel: String = "MODERATELY_ACTIVE",
  val weeklyPace: String = "LOSE_0_5",
  val goalType: String = "LOSE",
  val targetCalories: Int = 1950,
  val targetProteinGrams: Int = 145,
  val targetCarbsGrams: Int = 200,
  val targetFatsGrams: Int = 63,
  val cheatBonusCalories: Int = 450,
  val manualTargetsActive: Boolean = false,
  val onboardingCompleted: Boolean = false,
  val waterGoalMl: Int = 2800,
  val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "weight_readings")
data class WeightReadingEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val dateIso: String,
  val weightKg: Double,
  val bmi: Double,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "food_logs")
data class FoodLogEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val dateIso: String,
  val mealSlot: String,
  val foodName: String,
  val servingDescription: String,
  val calories: Int,
  val proteinGrams: Double,
  val carbsGrams: Double,
  val fatsGrams: Double,
  val notes: String = "",
  val sourceType: String = "manual",
  val localPhotoPath: String? = null,
  val groundingSources: String = "",
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "workout_logs")
data class WorkoutLogEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val dateIso: String,
  val title: String,
  val workoutType: String,
  val durationMinutes: Int,
  val stepsCount: Int = 0,
  val caloriesBurned: Int,
  val notes: String = "",
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "saved_foods")
data class SavedFoodEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val category: String,
  val servingDescription: String,
  val calories: Int,
  val proteinGrams: Double,
  val carbsGrams: Double,
  val fatsGrams: Double,
  val isCustom: Boolean = false,
  val isFavorite: Boolean = false,
  val barcode: String? = null,
  val notes: String = "",
)

@Entity(tableName = "saved_meals")
data class SavedMealEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val itemsSummary: String,
  val mealSlot: String = "BREAKFAST",
  val totalCalories: Int,
  val totalProteinGrams: Double,
  val totalCarbsGrams: Double,
  val totalFatsGrams: Double,
  val isFavorite: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "day_schedule")
data class DayScheduleEntity(
  @PrimaryKey val dayOfWeek: Int, // 0 = Monday .. 6 = Sunday
  val dayName: String,
  val targetCalories: Int,
  val proteinGrams: Int,
  val carbsGrams: Int,
  val fatsGrams: Int,
  val isCheatDay: Boolean = false,
  val cheatBonusCalories: Int = 0,
)

@Entity(tableName = "water_logs")
data class WaterLogEntity(
  @PrimaryKey val dateIso: String,
  val consumedMl: Int,
  val goalMl: Int,
)

@Entity(tableName = "coach_messages")
data class CoachMessageEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val role: String, // "user" or "assistant"
  val content: String,
  val createdAt: Long = System.currentTimeMillis(),
)
