package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import com.example.data.local.BackupManager
import com.example.data.local.CoachMessageEntity
import com.example.data.local.DayScheduleEntity
import com.example.data.local.FoodLogEntity
import com.example.data.local.IndianFoodSeedData
import com.example.data.local.MacroLensDao
import com.example.data.local.SavedFoodEntity
import com.example.data.local.SavedMealEntity
import com.example.data.local.SecurePreferences
import com.example.data.local.UserProfileEntity
import com.example.data.local.WaterLogEntity
import com.example.data.local.WeightReadingEntity
import com.example.data.local.WorkoutLogEntity
import com.example.domain.DateUtils
import com.example.domain.MacroTargets
import com.example.domain.NutritionCalculator
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class MacroLensRepository(
  private val context: Context,
  private val dao: MacroLensDao,
  val preferences: SecurePreferences,
) {
  val profile: Flow<UserProfileEntity?> = dao.observeProfile()
  val weightReadings: Flow<List<WeightReadingEntity>> = dao.observeWeightReadings()
  val allFoodLogs: Flow<List<FoodLogEntity>> = dao.observeAllFoodLogs()
  val savedFoods: Flow<List<SavedFoodEntity>> = dao.observeSavedFoods()
  val savedMeals: Flow<List<SavedMealEntity>> = dao.observeSavedMeals()
  val weeklySchedule: Flow<List<DayScheduleEntity>> = dao.observeWeeklySchedule()
  val coachMessages: Flow<List<CoachMessageEntity>> = dao.observeCoachMessages()

  fun foodLogsForDate(dateIso: String): Flow<List<FoodLogEntity>> = dao.observeFoodLogsForDate(dateIso)
  fun workoutLogsForDate(dateIso: String): Flow<List<WorkoutLogEntity>> = dao.observeWorkoutLogsForDate(dateIso)
  fun foodLogsSince(fromDateIso: String): Flow<List<FoodLogEntity>> = dao.observeFoodLogsSince(fromDateIso)
  fun workoutLogsSince(fromDateIso: String): Flow<List<WorkoutLogEntity>> = dao.observeWorkoutLogsSince(fromDateIso)
  fun waterForDate(dateIso: String): Flow<WaterLogEntity?> = dao.observeWaterForDate(dateIso)

  suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
    if (dao.countSavedFoods() == 0) {
      dao.insertSavedFoods(IndianFoodSeedData.defaultSavedFoods)
    }
    if (dao.countSavedMeals() == 0) {
      dao.insertSavedMeals(IndianFoodSeedData.defaultSavedMeals)
    }
  }

  suspend fun saveProfile(profile: UserProfileEntity) = dao.upsertProfile(profile)

  suspend fun getProfileOnce(): UserProfileEntity? = dao.getProfileOnce()

  suspend fun saveWeeklySchedule(schedule: List<DayScheduleEntity>) = dao.upsertWeeklySchedule(schedule)

  suspend fun getWeeklyScheduleOnce(): List<DayScheduleEntity> = dao.getWeeklyScheduleOnce()

  suspend fun addWeightReading(dateIso: String, weightKg: Double) {
    val profile = dao.getProfileOnce()
    val heightCm = profile?.heightCm ?: 175.0
    val bmi = NutritionCalculator.calculateBmi(weightKg, heightCm).bmi
    dao.insertWeightReading(
      WeightReadingEntity(
        dateIso = dateIso,
        weightKg = weightKg,
        bmi = bmi,
      ),
    )
    if (profile != null) {
      val latest = dao.getAllWeightReadingsOnce().firstOrNull()
      if (latest != null) {
        dao.upsertProfile(profile.copy(currentWeightKg = latest.weightKg, updatedAt = System.currentTimeMillis()))
      }
    }
  }

  suspend fun deleteWeightReading(reading: WeightReadingEntity) {
    dao.deleteWeightReading(reading)
    val profile = dao.getProfileOnce()
    val latest = dao.getAllWeightReadingsOnce().firstOrNull()
    if (profile != null && latest != null) {
      dao.upsertProfile(profile.copy(currentWeightKg = latest.weightKg, updatedAt = System.currentTimeMillis()))
    }
  }

  suspend fun addFoodLog(entry: FoodLogEntity): Long = dao.insertFoodLog(entry)
  suspend fun updateFoodLog(entry: FoodLogEntity) = dao.updateFoodLog(entry)
  suspend fun deleteFoodLog(entry: FoodLogEntity) = dao.deleteFoodLog(entry)
  suspend fun deleteFoodLogById(id: Long) = dao.deleteFoodLogById(id)

  suspend fun addWorkoutLog(entry: WorkoutLogEntity): Long = dao.insertWorkoutLog(entry)
  suspend fun updateWorkoutLog(entry: WorkoutLogEntity) = dao.updateWorkoutLog(entry)
  suspend fun deleteWorkoutLog(entry: WorkoutLogEntity) = dao.deleteWorkoutLog(entry)

  suspend fun addSavedFood(food: SavedFoodEntity): Long = dao.insertSavedFood(food)
  suspend fun updateSavedFood(food: SavedFoodEntity) = dao.updateSavedFood(food)
  suspend fun deleteSavedFood(food: SavedFoodEntity) = dao.deleteSavedFood(food)
  suspend fun findSavedFoodByBarcode(barcode: String): SavedFoodEntity? = dao.findSavedFoodByBarcode(barcode)

  suspend fun addSavedMeal(meal: SavedMealEntity): Long = dao.insertSavedMeal(meal)
  suspend fun updateSavedMeal(meal: SavedMealEntity) = dao.updateSavedMeal(meal)
  suspend fun deleteSavedMeal(meal: SavedMealEntity) = dao.deleteSavedMeal(meal)

  suspend fun adjustWater(dateIso: String, deltaMl: Int, currentMl: Int, goalMl: Int) {
    val updated = (currentMl + deltaMl).coerceIn(0, 8000)
    dao.upsertWaterLog(WaterLogEntity(dateIso = dateIso, consumedMl = updated, goalMl = goalMl))
  }

  suspend fun addCoachMessage(role: String, content: String) {
    dao.insertCoachMessage(CoachMessageEntity(role = role, content = content))
  }

  suspend fun clearCoachMessages() = dao.clearCoachMessages()

  suspend fun toggleTodayCheatDayAndRebalance(): Boolean {
    val profile = dao.getProfileOnce() ?: return false
    val schedule = dao.getWeeklyScheduleOnce()
    val prefs = preferences.getCurrentPreferences()
    val todayIdx = DateUtils.dayOfWeekMondayIndex(DateUtils.todayIso())
    val baseTargets = MacroTargets(
      calories = profile.targetCalories,
      proteinGrams = profile.targetProteinGrams,
      carbsGrams = profile.targetCarbsGrams,
      fatsGrams = profile.targetFatsGrams,
    )
    val bonus = profile.cheatBonusCalories.coerceAtLeast(350)
    val updated = NutritionCalculator.toggleCheatDayAndRebalance(
      currentSchedule = schedule,
      baseTargets = baseTargets,
      dayIndex = todayIdx,
      bonusCalories = bonus,
      rebalanceFutureOnly = prefs.rebalanceFutureOnly,
    )
    dao.upsertWeeklySchedule(updated)
    return updated.firstOrNull { it.dayOfWeek == todayIdx }?.isCheatDay == true
  }

  suspend fun saveBitmapToInternalStorage(bitmap: Bitmap): String? = withContext(Dispatchers.IO) {
    runCatching {
      val dir = File(context.filesDir, "meal_photos").apply { mkdirs() }
      val file = File(dir, "meal_${System.currentTimeMillis()}.jpg")
      FileOutputStream(file).use { out ->
        bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
      }
      file.absolutePath
    }.getOrNull()
  }

  suspend fun exportBackupJson(): String = BackupManager.exportJson(dao)

  suspend fun importBackupJson(rawJson: String): Result<String> = BackupManager.importJson(dao, rawJson)

  suspend fun resetAllLocalData() = withContext(Dispatchers.IO) {
    dao.clearFoodLogs()
    dao.clearWorkoutLogs()
    dao.clearWeightReadings()
    dao.clearWeeklySchedule()
    dao.clearWaterLogs()
    dao.clearCoachMessages()
    dao.clearSavedFoods()
    dao.clearSavedMeals()
    dao.upsertProfile(UserProfileEntity(onboardingCompleted = false))
    dao.insertSavedFoods(IndianFoodSeedData.defaultSavedFoods)
    dao.insertSavedMeals(IndianFoodSeedData.defaultSavedMeals)
    preferences.clearAll()
    File(context.filesDir, "meal_photos").deleteRecursively()
  }
}
