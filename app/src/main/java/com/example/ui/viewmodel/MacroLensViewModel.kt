package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppPreferences
import com.example.data.local.CoachMessageEntity
import com.example.data.local.DayScheduleEntity
import com.example.data.local.FoodLogEntity
import com.example.data.local.MacroLensDatabase
import com.example.data.local.SavedFoodEntity
import com.example.data.local.SavedMealEntity
import com.example.data.local.SecurePreferences
import com.example.data.local.UserProfileEntity
import com.example.data.local.WaterLogEntity
import com.example.data.local.WeightReadingEntity
import com.example.data.local.WorkoutLogEntity
import com.example.data.remote.GeminiClient
import com.example.data.remote.OpenFoodFactsClient
import com.example.data.repository.MacroLensRepository
import com.example.domain.AccentTheme
import com.example.domain.ActivityLevel
import com.example.domain.AiConnectionStatus
import com.example.domain.AiFoodEstimate
import com.example.domain.AiModelOption
import com.example.domain.DailyChartPoint
import com.example.domain.DateUtils
import com.example.domain.Gender
import com.example.domain.GoalType
import com.example.domain.LiveVisionSnapshot
import com.example.domain.MacroTargets
import com.example.domain.MealSlot
import com.example.domain.NutritionCalculator
import com.example.domain.WeeklyPace
import com.example.domain.WeightUnit
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class WeeklyOverviewStats(
  val totalEaten: Int = 0,
  val weeklyBudget: Int = 13650,
  val remainingBudget: Int = 13650,
  val averageProtein: Double = 0.0,
  val daysLogged: Int = 0,
  val cheatDaysCount: Int = 0,
)

data class UndoEvent(
  val message: String,
  val onUndo: suspend () -> Unit,
)

@OptIn(ExperimentalCoroutinesApi::class)
class MacroLensViewModel(application: Application) : AndroidViewModel(application) {
  private val db = MacroLensDatabase.getInstance(application)
  private val prefsStore = SecurePreferences(application)
  private val repository = MacroLensRepository(application, db.dao(), prefsStore)
  private val geminiClient = GeminiClient()
  private val openFoodFactsClient = OpenFoodFactsClient()

  private val _selectedDate = MutableStateFlow(DateUtils.todayIso())
  val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

  private val _aiStatus = MutableStateFlow(AiConnectionStatus.ONLINE)
  val aiStatus: StateFlow<AiConnectionStatus> = _aiStatus.asStateFlow()

  private val _pendingEstimate = MutableStateFlow<AiFoodEstimate?>(null)
  val pendingEstimate: StateFlow<AiFoodEstimate?> = _pendingEstimate.asStateFlow()

  private val _editingFoodLog = MutableStateFlow<FoodLogEntity?>(null)
  val editingFoodLog: StateFlow<FoodLogEntity?> = _editingFoodLog.asStateFlow()

  private val _isAiLoading = MutableStateFlow(false)
  val isAiLoading: StateFlow<Boolean> = _isAiLoading.asStateFlow()

  private val _aiError = MutableStateFlow<String?>(null)
  val aiError: StateFlow<String?> = _aiError.asStateFlow()

  private val _liveSnapshot = MutableStateFlow<LiveVisionSnapshot?>(null)
  val liveSnapshot: StateFlow<LiveVisionSnapshot?> = _liveSnapshot.asStateFlow()

  private val _isLiveFrameBusy = MutableStateFlow(false)
  val isLiveFrameBusy: StateFlow<Boolean> = _isLiveFrameBusy.asStateFlow()

  private val _liveError = MutableStateFlow<String?>(null)
  val liveError: StateFlow<String?> = _liveError.asStateFlow()

  private val _isCoachLoading = MutableStateFlow(false)
  val isCoachLoading: StateFlow<Boolean> = _isCoachLoading.asStateFlow()

  private val _coachError = MutableStateFlow<String?>(null)
  val coachError: StateFlow<String?> = _coachError.asStateFlow()

  private val _toastEvents = MutableSharedFlow<UndoEvent>(extraBufferCapacity = 4)
  val toastEvents: SharedFlow<UndoEvent> = _toastEvents.asSharedFlow()

  val preferences: StateFlow<AppPreferences> = prefsStore.preferencesFlow
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppPreferences())

  val profile: StateFlow<UserProfileEntity?> = repository.profile
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  private val _isProfileLoaded = MutableStateFlow(false)
  val isProfileLoaded: StateFlow<Boolean> = _isProfileLoaded.asStateFlow()

  val weightReadings: StateFlow<List<WeightReadingEntity>> = repository.weightReadings
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val savedFoods: StateFlow<List<SavedFoodEntity>> = repository.savedFoods
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val savedMeals: StateFlow<List<SavedMealEntity>> = repository.savedMeals
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val weeklySchedule: StateFlow<List<DayScheduleEntity>> = repository.weeklySchedule
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val coachMessages: StateFlow<List<CoachMessageEntity>> = repository.coachMessages
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val todayFoodLogs: StateFlow<List<FoodLogEntity>> = _selectedDate
    .flatMapLatest { repository.foodLogsForDate(it) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val todayWorkoutLogs: StateFlow<List<WorkoutLogEntity>> = _selectedDate
    .flatMapLatest { repository.workoutLogsForDate(it) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val todayWater: StateFlow<WaterLogEntity?> = _selectedDate
    .flatMapLatest { repository.waterForDate(it) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  private val last30DaysFood: StateFlow<List<FoodLogEntity>> = repository
    .foodLogsSince(DateUtils.daysAgoIso(29))
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  private val last30DaysWorkouts: StateFlow<List<WorkoutLogEntity>> = repository
    .workoutLogsSince(DateUtils.daysAgoIso(29))
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val weeklyChartPoints: StateFlow<List<DailyChartPoint>> = combine(
    last30DaysFood,
    last30DaysWorkouts,
    weeklySchedule,
    profile,
  ) { foods, workouts, schedule, userProfile ->
    buildChartPoints(daysBack = 6, useDayLabels = true, foods = foods, workouts = workouts, schedule = schedule, profile = userProfile)
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val monthlyChartPoints: StateFlow<List<DailyChartPoint>> = combine(
    last30DaysFood,
    last30DaysWorkouts,
    weeklySchedule,
    profile,
  ) { foods, workouts, schedule, userProfile ->
    buildChartPoints(daysBack = 29, useDayLabels = false, foods = foods, workouts = workouts, schedule = schedule, profile = userProfile)
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val weeklyOverview: StateFlow<WeeklyOverviewStats> = combine(
    last30DaysFood,
    weeklySchedule,
    profile,
  ) { foods, schedule, userProfile ->
    val weekDates = DateUtils.currentWeekMondayDates().toSet()
    val thisWeekFoods = foods.filter { it.dateIso in weekDates }
    val totalEaten = thisWeekFoods.sumOf { it.calories }
    val defaultDaily = userProfile?.targetCalories ?: 1950
    val budget = if (schedule.size == 7) schedule.sumOf { it.targetCalories } else defaultDaily * 7
    val grouped = thisWeekFoods.groupBy { it.dateIso }
    val avgProtein = if (grouped.isEmpty()) 0.0 else {
      grouped.values.map { list -> list.sumOf { it.proteinGrams } }.average()
    }
    WeeklyOverviewStats(
      totalEaten = totalEaten,
      weeklyBudget = budget,
      remainingBudget = budget - totalEaten,
      averageProtein = avgProtein,
      daysLogged = grouped.size,
      cheatDaysCount = schedule.count { it.isCheatDay },
    )
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WeeklyOverviewStats())

  init {
    viewModelScope.launch {
      repository.ensureSeeded()
      val existing = repository.getProfileOnce()
      if (existing == null) {
        repository.saveProfile(UserProfileEntity(onboardingCompleted = false))
      }
      _isProfileLoaded.value = true
    }
    _aiStatus.value = AiConnectionStatus.ONLINE
  }

  fun selectDate(dateIso: String) {
    _selectedDate.value = dateIso
  }

  fun todayTargetSchedule(): DayScheduleEntity? {
    val idx = DateUtils.dayOfWeekMondayIndex(_selectedDate.value)
    return weeklySchedule.value.firstOrNull { it.dayOfWeek == idx }
  }

  fun completeOnboarding(
    name: String,
    heightCm: Double,
    weightKg: Double,
    age: Int,
    gender: Gender,
    activityLevel: ActivityLevel,
    weeklyPace: WeeklyPace,
    targets: MacroTargets,
    schedule: List<DayScheduleEntity>,
    cheatBonusCalories: Int,
  ) {
    viewModelScope.launch {
      val profileEntity = UserProfileEntity(
        id = 1,
        name = name.trim(),
        heightCm = heightCm,
        currentWeightKg = weightKg,
        age = age,
        gender = gender.name,
        activityLevel = activityLevel.name,
        weeklyPace = weeklyPace.name,
        goalType = weeklyPace.goalType.name,
        targetCalories = targets.calories,
        targetProteinGrams = targets.proteinGrams,
        targetCarbsGrams = targets.carbsGrams,
        targetFatsGrams = targets.fatsGrams,
        cheatBonusCalories = cheatBonusCalories,
        manualTargetsActive = false,
        onboardingCompleted = true,
        updatedAt = System.currentTimeMillis(),
      )
      repository.saveProfile(profileEntity)
      repository.saveWeeklySchedule(schedule)
      repository.addWeightReading(DateUtils.todayIso(), weightKg)
    }
  }

  // --- Firebase AI Logic & Settings ---
  fun testAiConnection(
    model: AiModelOption = preferences.value.defaultModel,
    onResult: (Boolean, String) -> Unit = { _, _ -> },
  ) {
    viewModelScope.launch {
      _aiStatus.value = AiConnectionStatus.CHECKING
      val result = geminiClient.checkConnection(model)
      result.onSuccess { msg ->
        _aiStatus.value = AiConnectionStatus.ONLINE
        onResult(true, msg)
      }.onFailure { err ->
        _aiStatus.value = AiConnectionStatus.ERROR
        onResult(false, err.localizedMessage ?: "Could not reach Gemini via Firebase AI Logic.")
      }
    }
  }

  fun setDefaultModel(model: AiModelOption) = viewModelScope.launch { prefsStore.setDefaultModel(model) }
  fun setVideoModel(model: AiModelOption) = viewModelScope.launch { prefsStore.setVideoModel(model) }
  fun setSearchGrounding(enabled: Boolean) = viewModelScope.launch { prefsStore.setSearchGrounding(enabled) }
  fun setLiveVideoInterval(ms: Int) = viewModelScope.launch { prefsStore.setLiveVideoIntervalMs(ms) }
  fun setAccentTheme(theme: AccentTheme) = viewModelScope.launch { prefsStore.setAccentTheme(theme) }
  fun setWeightUnit(unit: WeightUnit) = viewModelScope.launch { prefsStore.setWeightUnit(unit) }
  fun setHapticsEnabled(enabled: Boolean) = viewModelScope.launch { prefsStore.setHapticsEnabled(enabled) }
  fun setRebalanceFutureOnly(futureOnly: Boolean) = viewModelScope.launch { prefsStore.setRebalanceFutureOnly(futureOnly) }

  // --- Food & AI Logging ---
  fun clearPendingEstimate() {
    _pendingEstimate.value = null
    _aiError.value = null
  }

  fun clearAiError() {
    _aiError.value = null
  }

  fun analyzeFoodText(description: String) {
    if (description.isBlank()) {
      _aiError.value = "Describe your meal first (e.g., \"2 chapatis with curd\")."
      return
    }
    viewModelScope.launch {
      _isAiLoading.value = true
      _aiError.value = null
      val prefs = preferences.value
      val result = geminiClient.analyzeFoodText(
        description = description,
        model = prefs.defaultModel,
      )
      _isAiLoading.value = false
      result.onSuccess { estimate ->
        _pendingEstimate.value = estimate
      }.onFailure { err ->
        _aiError.value = err.message ?: "Failed to analyze meal."
      }
    }
  }

  fun analyzeFoodImage(bitmap: Bitmap, extraHint: String = "") {
    viewModelScope.launch {
      _isAiLoading.value = true
      _aiError.value = null
      val savedPath = repository.saveBitmapToInternalStorage(bitmap)
      val prefs = preferences.value
      val result = geminiClient.analyzeFoodImage(
        bitmap = bitmap,
        extraHint = extraHint,
        model = prefs.defaultModel,
      )
      _isAiLoading.value = false
      result.onSuccess { estimate ->
        _pendingEstimate.value = estimate.copy(localPhotoPath = savedPath)
      }.onFailure { err ->
        _aiError.value = err.message ?: "Failed to analyze meal photo."
      }
    }
  }

  fun analyzeGalleryMedia(uri: Uri, isVideo: Boolean, extraHint: String = "") {
    viewModelScope.launch {
      _isAiLoading.value = true
      _aiError.value = null
      val app = getApplication<Application>()
      val prefs = preferences.value
      if (isVideo) {
        val videoData = withContext(Dispatchers.IO) {
          runCatching {
            val mime = app.contentResolver.getType(uri) ?: "video/mp4"
            val bytes = app.contentResolver.openInputStream(uri)?.use { input ->
              val buffer = ByteArrayOutputStream()
              val chunk = ByteArray(16 * 1024)
              var total = 0
              while (true) {
                val read = input.read(chunk)
                if (read == -1) break
                total += read
                if (total > 12 * 1024 * 1024) {
                  throw IllegalArgumentException("Please choose a shorter video clip (under 12 MB) or use Live Video scan.")
                }
                buffer.write(chunk, 0, read)
              }
              buffer.toByteArray()
            } ?: throw IllegalArgumentException("Could not read selected video.")
            Pair(bytes, mime)
          }
        }
        videoData.onFailure {
          _isAiLoading.value = false
          _aiError.value = it.message ?: "Unable to load video."
          return@launch
        }
        val (bytes, mime) = videoData.getOrThrow()
        val result = geminiClient.analyzeVideoClip(
          videoBytes = bytes,
          mimeType = mime,
          extraHint = extraHint,
          model = prefs.defaultModel,
        )
        _isAiLoading.value = false
        result.onSuccess { _pendingEstimate.value = it }
          .onFailure { _aiError.value = it.message ?: "Video analysis failed." }
      } else {
        val bitmap = withContext(Dispatchers.IO) {
          runCatching {
            app.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it) }
          }.getOrNull()
        }
        if (bitmap == null) {
          _isAiLoading.value = false
          _aiError.value = "Could not decode the selected image."
          return@launch
        }
        analyzeFoodImage(bitmap, extraHint)
      }
    }
  }

  // --- Live Video Streaming Analysis ---
  fun processLiveCameraFrame(bitmap: Bitmap) {
    if (_isLiveFrameBusy.value) return
    val prefs = preferences.value
    viewModelScope.launch {
      _isLiveFrameBusy.value = true
      _liveError.value = null
      val result = geminiClient.analyzeLiveVideoFrame(
        bitmap = bitmap,
        model = prefs.videoModel,
      )
      _isLiveFrameBusy.value = false
      result.onSuccess { snap ->
        _liveSnapshot.value = snap
      }.onFailure { err ->
        _liveError.value = err.message ?: "Live analysis frame failed."
      }
    }
  }

  fun captureLiveSnapshotToConfirm(snapshot: LiveVisionSnapshot, capturedFrame: Bitmap?) {
    viewModelScope.launch {
      val path = capturedFrame?.let { repository.saveBitmapToInternalStorage(it) }
      val summaryDesc = if (snapshot.ingredients.isEmpty()) {
        "Live camera scan"
      } else {
        snapshot.ingredients.joinToString(", ") { "${it.name} (${it.portion})" }
      }
      _pendingEstimate.value = AiFoodEstimate(
        foodName = snapshot.mealTitle.ifBlank { "Live scanned meal" },
        servingDescription = summaryDesc,
        calories = snapshot.totalCalories,
        proteinGrams = snapshot.totalProtein,
        carbsGrams = snapshot.totalCarbs,
        fatsGrams = snapshot.totalFats,
        notes = snapshot.notes,
        localPhotoPath = path,
        sourceType = "live_video",
        confidence = snapshot.confidence,
        detectedIngredients = snapshot.ingredients.map { "${it.name}: ${it.portion}" },
      )
    }
  }

  fun resetLiveSnapshot() {
    _liveSnapshot.value = null
    _liveError.value = null
  }

  // --- Barcode Scanning ---
  fun lookupBarcode(barcode: String, onDone: () -> Unit = {}) {
    viewModelScope.launch {
      _isAiLoading.value = true
      _aiError.value = null

      val localMatch = repository.findSavedFoodByBarcode(barcode)
      if (localMatch != null) {
        _isAiLoading.value = false
        _pendingEstimate.value = AiFoodEstimate(
          foodName = localMatch.name,
          servingDescription = localMatch.servingDescription,
          calories = localMatch.calories,
          proteinGrams = localMatch.proteinGrams,
          carbsGrams = localMatch.carbsGrams,
          fatsGrams = localMatch.fatsGrams,
          notes = "From your local saved foods",
          sourceType = "barcode",
        )
        onDone()
        return@launch
      }

      val offResult = openFoodFactsClient.lookupBarcode(barcode).getOrNull()
      if (offResult != null) {
        _isAiLoading.value = false
        _pendingEstimate.value = offResult
        onDone()
        return@launch
      }

      val prefs = preferences.value
      val aiFallback = geminiClient.lookupBarcodeWithAi(
        barcode = barcode,
        productHint = "",
        model = prefs.defaultModel,
      )
      _isAiLoading.value = false
      aiFallback.onSuccess {
        _pendingEstimate.value = it
        onDone()
      }.onFailure { err ->
        _aiError.value = err.message ?: "Barcode not found."
      }
    }
  }

  // --- Direct Saving / Editing ---
  fun confirmSaveFood(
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
    alsoSaveToLibrary: Boolean = false,
  ) {
    viewModelScope.launch {
      val existingEdit = _editingFoodLog.value
      if (existingEdit != null) {
        repository.updateFoodLog(
          existingEdit.copy(
            foodName = name.trim(),
            servingDescription = serving.trim(),
            calories = calories,
            proteinGrams = protein,
            carbsGrams = carbs,
            fatsGrams = fats,
            mealSlot = slot.name,
            notes = notes.trim(),
          ),
        )
        _editingFoodLog.value = null
        emitToast("Updated ${name.trim()}")
      } else {
        repository.addFoodLog(
          FoodLogEntity(
            dateIso = _selectedDate.value,
            mealSlot = slot.name,
            foodName = name.trim(),
            servingDescription = serving.trim(),
            calories = calories,
            proteinGrams = protein,
            carbsGrams = carbs,
            fatsGrams = fats,
            notes = notes.trim(),
            sourceType = sourceType,
            localPhotoPath = localPhotoPath,
            groundingSources = groundingSources.joinToString(" · "),
          ),
        )
        if (alsoSaveToLibrary) {
          repository.addSavedFood(
            SavedFoodEntity(
              name = name.trim(),
              category = "Custom",
              servingDescription = serving.trim(),
              calories = calories,
              proteinGrams = protein,
              carbsGrams = carbs,
              fatsGrams = fats,
              isCustom = true,
              isFavorite = true,
              notes = notes.trim(),
            ),
          )
        }
        emitToast("Logged ${name.trim()} ($calories kcal)")
      }
      _pendingEstimate.value = null
    }
  }

  fun startEditingFoodLog(entry: FoodLogEntity) {
    _editingFoodLog.value = entry
  }

  fun cancelEditingFoodLog() {
    _editingFoodLog.value = null
  }

  fun deleteFoodLog(entry: FoodLogEntity) {
    viewModelScope.launch {
      repository.deleteFoodLog(entry)
      _toastEvents.tryEmit(
        UndoEvent("Deleted ${entry.foodName}") {
          repository.addFoodLog(entry.copy(id = 0))
        },
      )
    }
  }

  fun logSavedFood(food: SavedFoodEntity, slot: MealSlot, multiplier: Double = 1.0) {
    viewModelScope.launch {
      val kcal = (food.calories * multiplier).toInt()
      repository.addFoodLog(
        FoodLogEntity(
          dateIso = _selectedDate.value,
          mealSlot = slot.name,
          foodName = food.name,
          servingDescription = if (multiplier == 1.0) food.servingDescription else "${String.format(java.util.Locale.US, "%.1f", multiplier)}× ${food.servingDescription}",
          calories = kcal,
          proteinGrams = food.proteinGrams * multiplier,
          carbsGrams = food.carbsGrams * multiplier,
          fatsGrams = food.fatsGrams * multiplier,
          notes = food.notes,
          sourceType = "library",
        ),
      )
      emitToast("Logged ${food.name} ($kcal kcal)")
    }
  }

  fun logSavedMeal(meal: SavedMealEntity) {
    viewModelScope.launch {
      repository.addFoodLog(
        FoodLogEntity(
          dateIso = _selectedDate.value,
          mealSlot = meal.mealSlot,
          foodName = meal.name,
          servingDescription = meal.itemsSummary,
          calories = meal.totalCalories,
          proteinGrams = meal.totalProteinGrams,
          carbsGrams = meal.totalCarbsGrams,
          fatsGrams = meal.totalFatsGrams,
          sourceType = "saved_meal",
        ),
      )
      emitToast("Logged ${meal.name} (${meal.totalCalories} kcal)")
    }
  }

  fun toggleSavedFoodFavorite(food: SavedFoodEntity) {
    viewModelScope.launch {
      repository.updateSavedFood(food.copy(isFavorite = !food.isFavorite))
    }
  }

  fun addCustomSavedFood(name: String, category: String, serving: String, calories: Int, protein: Double, carbs: Double, fats: Double) {
    viewModelScope.launch {
      repository.addSavedFood(
        SavedFoodEntity(
          name = name.trim(),
          category = category.ifBlank { "Custom" },
          servingDescription = serving.ifBlank { "1 serving" },
          calories = calories,
          proteinGrams = protein,
          carbsGrams = carbs,
          fatsGrams = fats,
          isCustom = true,
          isFavorite = true,
        ),
      )
      emitToast("Saved $name to library")
    }
  }

  fun logWorkout(title: String, type: String, durationMin: Int, stepsCount: Int, caloriesBurned: Int) {
    viewModelScope.launch {
      repository.addWorkoutLog(
        WorkoutLogEntity(
          dateIso = _selectedDate.value,
          title = title.trim(),
          workoutType = type,
          durationMinutes = durationMin,
          stepsCount = stepsCount,
          caloriesBurned = caloriesBurned,
        ),
      )
      emitToast("Logged $title (-$caloriesBurned kcal)")
    }
  }

  fun deleteWorkoutLog(entry: WorkoutLogEntity) {
    viewModelScope.launch {
      repository.deleteWorkoutLog(entry)
      _toastEvents.tryEmit(
        UndoEvent("Deleted ${entry.title}") {
          repository.addWorkoutLog(entry.copy(id = 0))
        },
      )
    }
  }

  fun adjustWater(deltaMl: Int) {
    viewModelScope.launch {
      val current = todayWater.value?.consumedMl ?: 0
      val goal = profile.value?.waterGoalMl ?: 2800
      repository.adjustWater(_selectedDate.value, deltaMl, current, goal)
    }
  }

  fun toggleTodayCheatDay() {
    viewModelScope.launch {
      val nowCheat = repository.toggleTodayCheatDayAndRebalance()
      emitToast(
        if (nowCheat) "Today marked as Cheat Day — remaining week rebalanced"
        else "Cheat Day removed — targets restored evenly",
      )
    }
  }

  // --- Body & Targets ---
  fun saveManualTargets(calories: Int, protein: Int, carbs: Int, fats: Int) {
    viewModelScope.launch {
      val current = profile.value ?: return@launch
      repository.saveProfile(
        current.copy(
          targetCalories = calories,
          targetProteinGrams = protein,
          targetCarbsGrams = carbs,
          targetFatsGrams = fats,
          manualTargetsActive = true,
          updatedAt = System.currentTimeMillis(),
        ),
      )
      val currentCheats = weeklySchedule.value.filter { it.isCheatDay }.map { it.dayOfWeek }.toSet()
      val updatedSchedule = NutritionCalculator.buildWeeklySchedule(
        MacroTargets(calories, protein, carbs, fats),
        currentCheats,
        current.cheatBonusCalories,
      )
      repository.saveWeeklySchedule(updatedSchedule)
      emitToast("Manual daily targets saved")
    }
  }

  fun saveBodyBasics(
    heightCm: Double,
    weightKg: Double,
    activityLevel: ActivityLevel,
    goalType: GoalType,
    weeklyPace: WeeklyPace,
    cheatBonusCalories: Int,
    scheduleCheatDays: Set<Int>,
    recalculateTargets: Boolean,
  ) {
    viewModelScope.launch {
      val current = profile.value ?: UserProfileEntity()
      val targets = if (recalculateTargets) {
        NutritionCalculator.calculateTargets(
          weightKg = weightKg,
          heightCm = heightCm,
          age = current.age,
          gender = Gender.entries.firstOrNull { it.name == current.gender } ?: Gender.MALE,
          activityLevel = activityLevel,
          weeklyPace = weeklyPace,
        )
      } else {
        MacroTargets(
          current.targetCalories,
          current.targetProteinGrams,
          current.targetCarbsGrams,
          current.targetFatsGrams,
        )
      }
      repository.saveProfile(
        current.copy(
          heightCm = heightCm,
          currentWeightKg = weightKg,
          activityLevel = activityLevel.name,
          goalType = goalType.name,
          weeklyPace = weeklyPace.name,
          targetCalories = targets.calories,
          targetProteinGrams = targets.proteinGrams,
          targetCarbsGrams = targets.carbsGrams,
          targetFatsGrams = targets.fatsGrams,
          cheatBonusCalories = cheatBonusCalories,
          manualTargetsActive = if (recalculateTargets) false else current.manualTargetsActive,
          updatedAt = System.currentTimeMillis(),
        ),
      )
      val schedule = NutritionCalculator.buildWeeklySchedule(targets, scheduleCheatDays, cheatBonusCalories)
      repository.saveWeeklySchedule(schedule)
      emitToast(if (recalculateTargets) "Personalized targets calculated (${targets.calories} kcal)" else "Body data saved")
    }
  }

  fun updateProfileBasics(name: String, age: Int, heightCm: Double, gender: Gender) {
    viewModelScope.launch {
      val current = profile.value ?: return@launch
      repository.saveProfile(
        current.copy(
          name = name.trim(),
          age = age.coerceIn(13, 100),
          heightCm = heightCm.coerceIn(100.0, 240.0),
          gender = gender.name,
          updatedAt = System.currentTimeMillis(),
        ),
      )
      emitToast("Profile updated")
    }
  }

  fun addWeightReading(dateIso: String, weightKg: Double) {
    viewModelScope.launch {
      repository.addWeightReading(dateIso, weightKg)
      emitToast("Weight reading added")
    }
  }

  fun deleteWeightReading(reading: WeightReadingEntity) {
    viewModelScope.launch {
      repository.deleteWeightReading(reading)
      emitToast("Weight reading removed")
    }
  }

  // --- AI Progress Coach ---
  fun generateInitialCoachInsight() {
    val summary = buildMetricsSummaryForCoach()
    val prompt = "Analyze my recent calorie intake vs. targets, protein average, cheat-day balance, and latest weight trend. Give me 3 sharp actionable takeaways tailored to Indian meals."
    sendCoachMessage(prompt, summary)
  }

  fun sendCoachFollowUp(question: String) {
    if (question.isBlank()) return
    sendCoachMessage(question.trim(), buildMetricsSummaryForCoach())
  }

  private fun sendCoachMessage(prompt: String, metricsSummary: String) {
    viewModelScope.launch {
      _isCoachLoading.value = true
      _coachError.value = null
      val prior = coachMessages.value
      repository.addCoachMessage("user", prompt)
      val prefs = preferences.value
      val result = geminiClient.generateCoachResponse(
        metricsSummary = metricsSummary,
        history = prior,
        userPrompt = prompt,
        model = prefs.defaultModel,
      )
      _isCoachLoading.value = false
      result.onSuccess { reply ->
        repository.addCoachMessage("assistant", reply)
      }.onFailure { err ->
        _coachError.value = err.message ?: "Coach could not respond right now."
      }
    }
  }

  fun clearCoachChat() {
    viewModelScope.launch { repository.clearCoachMessages() }
  }

  // --- Backup & Reset ---
  suspend fun generateBackupJson(): String = repository.exportBackupJson()

  fun restoreBackupJson(rawJson: String) {
    viewModelScope.launch {
      val result = repository.importBackupJson(rawJson)
      result.onSuccess { emitToast(it) }
        .onFailure { emitToast(it.message ?: "Import failed") }
    }
  }

  fun resetAllData() {
    viewModelScope.launch {
      repository.resetAllLocalData()
      emitToast("All local data reset")
    }
  }

  private fun emitToast(msg: String) {
    _toastEvents.tryEmit(UndoEvent(msg) {})
  }

  private fun buildMetricsSummaryForCoach(): String {
    val p = profile.value
    val ov = weeklyOverview.value
    val latestWeight = weightReadings.value.firstOrNull()?.weightKg ?: p?.currentWeightKg ?: 0.0
    val bmi = NutritionCalculator.calculateBmi(latestWeight, p?.heightCm ?: 175.0)
    val recentDays = weeklyChartPoints.value.joinToString("\n") {
      "- ${it.date}: eaten ${it.eaten} kcal, exercise ${it.exercise} kcal, target ${it.target} kcal${if (it.isCheatDay) " (Cheat Day)" else ""}, protein ${it.protein.toInt()}g"
    }
    return """
Name: ${p?.name ?: "User"}
Weight: $latestWeight kg (BMI ${bmi.bmi}, ${bmi.category})
Goal: ${p?.goalType ?: "LOSE"}, Base target: ${p?.targetCalories ?: 1950} kcal, Protein target: ${p?.targetProteinGrams ?: 145}g
This week eaten: ${ov.totalEaten} / ${ov.weeklyBudget} kcal (remaining ${ov.remainingBudget} kcal, avg protein ${ov.averageProtein.toInt()}g across ${ov.daysLogged} logged days)
Last 7 days:
$recentDays
""".trimIndent()
  }

  private fun buildChartPoints(
    daysBack: Int,
    useDayLabels: Boolean,
    foods: List<FoodLogEntity>,
    workouts: List<WorkoutLogEntity>,
    schedule: List<DayScheduleEntity>,
    profile: UserProfileEntity?,
  ): List<DailyChartPoint> {
    val foodsByDate = foods.groupBy { it.dateIso }
    val workoutsByDate = workouts.groupBy { it.dateIso }
    val fallbackTarget = profile?.targetCalories ?: 1950
    return (daysBack downTo 0).map { offset ->
      val date = DateUtils.daysAgoIso(offset)
      val dayIdx = DateUtils.dayOfWeekMondayIndex(date)
      val sched = schedule.firstOrNull { it.dayOfWeek == dayIdx }
      val dayFoods = foodsByDate[date].orEmpty()
      val dayWorkouts = workoutsByDate[date].orEmpty()
      DailyChartPoint(
        date = date,
        shortLabel = DateUtils.shortLabel(date, useDayOfWeek = useDayLabels),
        eaten = dayFoods.sumOf { it.calories },
        exercise = dayWorkouts.sumOf { it.caloriesBurned },
        target = sched?.targetCalories ?: fallbackTarget,
        protein = dayFoods.sumOf { it.proteinGrams },
        isCheatDay = sched?.isCheatDay == true,
      )
    }
  }
}
