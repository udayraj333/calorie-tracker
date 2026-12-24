package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MacroLensDao {
  // User Profile
  @Query("SELECT * FROM user_profile WHERE id = 1")
  fun observeProfile(): Flow<UserProfileEntity?>

  @Query("SELECT * FROM user_profile WHERE id = 1")
  suspend fun getProfileOnce(): UserProfileEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertProfile(profile: UserProfileEntity)

  // Weight Readings
  @Query("SELECT * FROM weight_readings ORDER BY dateIso DESC, createdAt DESC")
  fun observeWeightReadings(): Flow<List<WeightReadingEntity>>

  @Query("SELECT * FROM weight_readings ORDER BY dateIso DESC, createdAt DESC")
  suspend fun getAllWeightReadingsOnce(): List<WeightReadingEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertWeightReading(reading: WeightReadingEntity): Long

  @Delete
  suspend fun deleteWeightReading(reading: WeightReadingEntity)

  @Query("DELETE FROM weight_readings")
  suspend fun clearWeightReadings()

  // Food Logs
  @Query("SELECT * FROM food_logs WHERE dateIso = :dateIso ORDER BY createdAt DESC")
  fun observeFoodLogsForDate(dateIso: String): Flow<List<FoodLogEntity>>

  @Query("SELECT * FROM food_logs ORDER BY dateIso DESC, createdAt DESC")
  fun observeAllFoodLogs(): Flow<List<FoodLogEntity>>

  @Query("SELECT * FROM food_logs WHERE dateIso >= :fromDateIso ORDER BY dateIso ASC")
  fun observeFoodLogsSince(fromDateIso: String): Flow<List<FoodLogEntity>>

  @Query("SELECT * FROM food_logs ORDER BY dateIso DESC, createdAt DESC")
  suspend fun getAllFoodLogsOnce(): List<FoodLogEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertFoodLog(entry: FoodLogEntity): Long

  @Update
  suspend fun updateFoodLog(entry: FoodLogEntity)

  @Delete
  suspend fun deleteFoodLog(entry: FoodLogEntity)

  @Query("DELETE FROM food_logs WHERE id = :id")
  suspend fun deleteFoodLogById(id: Long)

  @Query("DELETE FROM food_logs")
  suspend fun clearFoodLogs()

  // Workout Logs
  @Query("SELECT * FROM workout_logs WHERE dateIso = :dateIso ORDER BY createdAt DESC")
  fun observeWorkoutLogsForDate(dateIso: String): Flow<List<WorkoutLogEntity>>

  @Query("SELECT * FROM workout_logs WHERE dateIso >= :fromDateIso ORDER BY dateIso ASC")
  fun observeWorkoutLogsSince(fromDateIso: String): Flow<List<WorkoutLogEntity>>

  @Query("SELECT * FROM workout_logs ORDER BY dateIso DESC, createdAt DESC")
  suspend fun getAllWorkoutLogsOnce(): List<WorkoutLogEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertWorkoutLog(entry: WorkoutLogEntity): Long

  @Update
  suspend fun updateWorkoutLog(entry: WorkoutLogEntity)

  @Delete
  suspend fun deleteWorkoutLog(entry: WorkoutLogEntity)

  @Query("DELETE FROM workout_logs WHERE id = :id")
  suspend fun deleteWorkoutLogById(id: Long)

  @Query("DELETE FROM workout_logs")
  suspend fun clearWorkoutLogs()

  // Saved Foods
  @Query("SELECT * FROM saved_foods ORDER BY isFavorite DESC, isCustom DESC, name ASC")
  fun observeSavedFoods(): Flow<List<SavedFoodEntity>>

  @Query("SELECT * FROM saved_foods WHERE barcode = :barcode LIMIT 1")
  suspend fun findSavedFoodByBarcode(barcode: String): SavedFoodEntity?

  @Query("SELECT COUNT(*) FROM saved_foods")
  suspend fun countSavedFoods(): Int

  @Query("SELECT * FROM saved_foods")
  suspend fun getAllSavedFoodsOnce(): List<SavedFoodEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSavedFood(food: SavedFoodEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSavedFoods(foods: List<SavedFoodEntity>)

  @Update
  suspend fun updateSavedFood(food: SavedFoodEntity)

  @Delete
  suspend fun deleteSavedFood(food: SavedFoodEntity)

  @Query("DELETE FROM saved_foods")
  suspend fun clearSavedFoods()

  // Saved Meals
  @Query("SELECT * FROM saved_meals ORDER BY isFavorite DESC, createdAt DESC")
  fun observeSavedMeals(): Flow<List<SavedMealEntity>>

  @Query("SELECT COUNT(*) FROM saved_meals")
  suspend fun countSavedMeals(): Int

  @Query("SELECT * FROM saved_meals")
  suspend fun getAllSavedMealsOnce(): List<SavedMealEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSavedMeal(meal: SavedMealEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSavedMeals(meals: List<SavedMealEntity>)

  @Update
  suspend fun updateSavedMeal(meal: SavedMealEntity)

  @Delete
  suspend fun deleteSavedMeal(meal: SavedMealEntity)

  @Query("DELETE FROM saved_meals")
  suspend fun clearSavedMeals()

  // Weekly Schedule
  @Query("SELECT * FROM day_schedule ORDER BY dayOfWeek ASC")
  fun observeWeeklySchedule(): Flow<List<DayScheduleEntity>>

  @Query("SELECT * FROM day_schedule ORDER BY dayOfWeek ASC")
  suspend fun getWeeklyScheduleOnce(): List<DayScheduleEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertWeeklySchedule(days: List<DayScheduleEntity>)

  @Query("DELETE FROM day_schedule")
  suspend fun clearWeeklySchedule()

  // Water Log
  @Query("SELECT * FROM water_logs WHERE dateIso = :dateIso")
  fun observeWaterForDate(dateIso: String): Flow<WaterLogEntity?>

  @Query("SELECT * FROM water_logs")
  suspend fun getAllWaterLogsOnce(): List<WaterLogEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertWaterLog(water: WaterLogEntity)

  @Query("DELETE FROM water_logs")
  suspend fun clearWaterLogs()

  // Coach Messages
  @Query("SELECT * FROM coach_messages ORDER BY createdAt ASC")
  fun observeCoachMessages(): Flow<List<CoachMessageEntity>>

  @Query("SELECT * FROM coach_messages ORDER BY createdAt ASC")
  suspend fun getAllCoachMessagesOnce(): List<CoachMessageEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertCoachMessage(msg: CoachMessageEntity): Long

  @Query("DELETE FROM coach_messages")
  suspend fun clearCoachMessages()
}
