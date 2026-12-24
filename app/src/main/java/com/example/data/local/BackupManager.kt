package com.example.data.local

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

object BackupManager {
  private const val BACKUP_VERSION = 1

  /**
   * Exports 100% of local user data (explicitly EXCLUDING the Gemini API key for security).
   */
  suspend fun exportJson(dao: MacroLensDao): String = withContext(Dispatchers.IO) {
    val root = JSONObject()
    root.put("app", "MacroLens")
    root.put("version", BACKUP_VERSION)
    root.put("exportedAt", System.currentTimeMillis())

    dao.getProfileOnce()?.let { p ->
      root.put(
        "profile",
        JSONObject().apply {
          put("name", p.name)
          put("heightCm", p.heightCm)
          put("currentWeightKg", p.currentWeightKg)
          put("age", p.age)
          put("gender", p.gender)
          put("activityLevel", p.activityLevel)
          put("weeklyPace", p.weeklyPace)
          put("goalType", p.goalType)
          put("targetCalories", p.targetCalories)
          put("targetProteinGrams", p.targetProteinGrams)
          put("targetCarbsGrams", p.targetCarbsGrams)
          put("targetFatsGrams", p.targetFatsGrams)
          put("cheatBonusCalories", p.cheatBonusCalories)
          put("manualTargetsActive", p.manualTargetsActive)
          put("onboardingCompleted", p.onboardingCompleted)
          put("waterGoalMl", p.waterGoalMl)
        },
      )
    }

    val weightsArr = JSONArray()
    dao.getAllWeightReadingsOnce().forEach { w ->
      weightsArr.put(
        JSONObject().apply {
          put("dateIso", w.dateIso)
          put("weightKg", w.weightKg)
          put("bmi", w.bmi)
          put("createdAt", w.createdAt)
        },
      )
    }
    root.put("weightReadings", weightsArr)

    val foodLogsArr = JSONArray()
    dao.getAllFoodLogsOnce().forEach { f ->
      foodLogsArr.put(
        JSONObject().apply {
          put("dateIso", f.dateIso)
          put("mealSlot", f.mealSlot)
          put("foodName", f.foodName)
          put("servingDescription", f.servingDescription)
          put("calories", f.calories)
          put("proteinGrams", f.proteinGrams)
          put("carbsGrams", f.carbsGrams)
          put("fatsGrams", f.fatsGrams)
          put("notes", f.notes)
          put("sourceType", f.sourceType)
          put("groundingSources", f.groundingSources)
          put("createdAt", f.createdAt)
        },
      )
    }
    root.put("foodLogs", foodLogsArr)

    val workoutArr = JSONArray()
    dao.getAllWorkoutLogsOnce().forEach { w ->
      workoutArr.put(
        JSONObject().apply {
          put("dateIso", w.dateIso)
          put("title", w.title)
          put("workoutType", w.workoutType)
          put("durationMinutes", w.durationMinutes)
          put("stepsCount", w.stepsCount)
          put("caloriesBurned", w.caloriesBurned)
          put("notes", w.notes)
          put("createdAt", w.createdAt)
        },
      )
    }
    root.put("workoutLogs", workoutArr)

    val savedFoodsArr = JSONArray()
    dao.getAllSavedFoodsOnce().forEach { sf ->
      savedFoodsArr.put(
        JSONObject().apply {
          put("name", sf.name)
          put("category", sf.category)
          put("servingDescription", sf.servingDescription)
          put("calories", sf.calories)
          put("proteinGrams", sf.proteinGrams)
          put("carbsGrams", sf.carbsGrams)
          put("fatsGrams", sf.fatsGrams)
          put("isCustom", sf.isCustom)
          put("isFavorite", sf.isFavorite)
          put("barcode", sf.barcode ?: JSONObject.NULL)
          put("notes", sf.notes)
        },
      )
    }
    root.put("savedFoods", savedFoodsArr)

    val savedMealsArr = JSONArray()
    dao.getAllSavedMealsOnce().forEach { sm ->
      savedMealsArr.put(
        JSONObject().apply {
          put("name", sm.name)
          put("itemsSummary", sm.itemsSummary)
          put("mealSlot", sm.mealSlot)
          put("totalCalories", sm.totalCalories)
          put("totalProteinGrams", sm.totalProteinGrams)
          put("totalCarbsGrams", sm.totalCarbsGrams)
          put("totalFatsGrams", sm.totalFatsGrams)
          put("isFavorite", sm.isFavorite)
          put("createdAt", sm.createdAt)
        },
      )
    }
    root.put("savedMeals", savedMealsArr)

    val scheduleArr = JSONArray()
    dao.getWeeklyScheduleOnce().forEach { d ->
      scheduleArr.put(
        JSONObject().apply {
          put("dayOfWeek", d.dayOfWeek)
          put("dayName", d.dayName)
          put("targetCalories", d.targetCalories)
          put("proteinGrams", d.proteinGrams)
          put("carbsGrams", d.carbsGrams)
          put("fatsGrams", d.fatsGrams)
          put("isCheatDay", d.isCheatDay)
          put("cheatBonusCalories", d.cheatBonusCalories)
        },
      )
    }
    root.put("daySchedule", scheduleArr)

    val waterArr = JSONArray()
    dao.getAllWaterLogsOnce().forEach { wl ->
      waterArr.put(
        JSONObject().apply {
          put("dateIso", wl.dateIso)
          put("consumedMl", wl.consumedMl)
          put("goalMl", wl.goalMl)
        },
      )
    }
    root.put("waterLogs", waterArr)

    root.toString(2)
  }

  suspend fun importJson(dao: MacroLensDao, rawJson: String): Result<String> = withContext(Dispatchers.IO) {
    runCatching {
      val root = JSONObject(rawJson)
      val appName = root.optString("app")
      if (appName != "MacroLens" && !root.has("foodLogs") && !root.has("profile")) {
        throw IllegalArgumentException("This file does not look like a MacroLens backup.")
      }

      root.optJSONObject("profile")?.let { p ->
        dao.upsertProfile(
          UserProfileEntity(
            id = 1,
            name = p.optString("name", ""),
            heightCm = p.optDouble("heightCm", 175.0),
            currentWeightKg = p.optDouble("currentWeightKg", 75.0),
            age = p.optInt("age", 27),
            gender = p.optString("gender", "MALE"),
            activityLevel = p.optString("activityLevel", "MODERATELY_ACTIVE"),
            weeklyPace = p.optString("weeklyPace", "LOSE_0_5"),
            goalType = p.optString("goalType", "LOSE"),
            targetCalories = p.optInt("targetCalories", 1950),
            targetProteinGrams = p.optInt("targetProteinGrams", 145),
            targetCarbsGrams = p.optInt("targetCarbsGrams", 200),
            targetFatsGrams = p.optInt("targetFatsGrams", 63),
            cheatBonusCalories = p.optInt("cheatBonusCalories", 450),
            manualTargetsActive = p.optBoolean("manualTargetsActive", false),
            onboardingCompleted = p.optBoolean("onboardingCompleted", true),
            waterGoalMl = p.optInt("waterGoalMl", 2800),
          ),
        )
      }

      var restoredEntries = 0

      root.optJSONArray("weightReadings")?.let { arr ->
        dao.clearWeightReadings()
        for (i in 0 until arr.length()) {
          val o = arr.getJSONObject(i)
          dao.insertWeightReading(
            WeightReadingEntity(
              dateIso = o.optString("dateIso"),
              weightKg = o.optDouble("weightKg"),
              bmi = o.optDouble("bmi"),
              createdAt = o.optLong("createdAt", System.currentTimeMillis()),
            ),
          )
        }
      }

      root.optJSONArray("foodLogs")?.let { arr ->
        dao.clearFoodLogs()
        for (i in 0 until arr.length()) {
          val o = arr.getJSONObject(i)
          dao.insertFoodLog(
            FoodLogEntity(
              dateIso = o.optString("dateIso"),
              mealSlot = o.optString("mealSlot", "LUNCH"),
              foodName = o.optString("foodName"),
              servingDescription = o.optString("servingDescription"),
              calories = o.optInt("calories"),
              proteinGrams = o.optDouble("proteinGrams"),
              carbsGrams = o.optDouble("carbsGrams"),
              fatsGrams = o.optDouble("fatsGrams"),
              notes = o.optString("notes", ""),
              sourceType = o.optString("sourceType", "backup"),
              groundingSources = o.optString("groundingSources", ""),
              createdAt = o.optLong("createdAt", System.currentTimeMillis()),
            ),
          )
          restoredEntries++
        }
      }

      root.optJSONArray("workoutLogs")?.let { arr ->
        dao.clearWorkoutLogs()
        for (i in 0 until arr.length()) {
          val o = arr.getJSONObject(i)
          dao.insertWorkoutLog(
            WorkoutLogEntity(
              dateIso = o.optString("dateIso"),
              title = o.optString("title"),
              workoutType = o.optString("workoutType", "Strength"),
              durationMinutes = o.optInt("durationMinutes"),
              stepsCount = o.optInt("stepsCount", 0),
              caloriesBurned = o.optInt("caloriesBurned"),
              notes = o.optString("notes", ""),
              createdAt = o.optLong("createdAt", System.currentTimeMillis()),
            ),
          )
          restoredEntries++
        }
      }

      root.optJSONArray("savedFoods")?.let { arr ->
        if (arr.length() > 0) {
          dao.clearSavedFoods()
          val list = mutableListOf<SavedFoodEntity>()
          for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            list.add(
              SavedFoodEntity(
                name = o.optString("name"),
                category = o.optString("category", "General"),
                servingDescription = o.optString("servingDescription"),
                calories = o.optInt("calories"),
                proteinGrams = o.optDouble("proteinGrams"),
                carbsGrams = o.optDouble("carbsGrams"),
                fatsGrams = o.optDouble("fatsGrams"),
                isCustom = o.optBoolean("isCustom", false),
                isFavorite = o.optBoolean("isFavorite", false),
                barcode = if (o.isNull("barcode")) null else o.optString("barcode"),
                notes = o.optString("notes", ""),
              ),
            )
          }
          dao.insertSavedFoods(list)
        }
      }

      root.optJSONArray("savedMeals")?.let { arr ->
        if (arr.length() > 0) {
          dao.clearSavedMeals()
          val list = mutableListOf<SavedMealEntity>()
          for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            list.add(
              SavedMealEntity(
                name = o.optString("name"),
                itemsSummary = o.optString("itemsSummary"),
                mealSlot = o.optString("mealSlot", "BREAKFAST"),
                totalCalories = o.optInt("totalCalories"),
                totalProteinGrams = o.optDouble("totalProteinGrams"),
                totalCarbsGrams = o.optDouble("totalCarbsGrams"),
                totalFatsGrams = o.optDouble("totalFatsGrams"),
                isFavorite = o.optBoolean("isFavorite", false),
                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
              ),
            )
          }
          dao.insertSavedMeals(list)
        }
      }

      root.optJSONArray("daySchedule")?.let { arr ->
        if (arr.length() == 7) {
          val list = mutableListOf<DayScheduleEntity>()
          for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            list.add(
              DayScheduleEntity(
                dayOfWeek = o.optInt("dayOfWeek", i),
                dayName = o.optString("dayName"),
                targetCalories = o.optInt("targetCalories"),
                proteinGrams = o.optInt("proteinGrams"),
                carbsGrams = o.optInt("carbsGrams"),
                fatsGrams = o.optInt("fatsGrams"),
                isCheatDay = o.optBoolean("isCheatDay", false),
                cheatBonusCalories = o.optInt("cheatBonusCalories", 0),
              ),
            )
          }
          dao.upsertWeeklySchedule(list)
        }
      }

      root.optJSONArray("waterLogs")?.let { arr ->
        dao.clearWaterLogs()
        for (i in 0 until arr.length()) {
          val o = arr.getJSONObject(i)
          dao.upsertWaterLog(
            WaterLogEntity(
              dateIso = o.optString("dateIso"),
              consumedMl = o.optInt("consumedMl"),
              goalMl = o.optInt("goalMl", 2800),
            ),
          )
        }
      }

      "Restored backup ($restoredEntries log entries)."
    }
  }
}
