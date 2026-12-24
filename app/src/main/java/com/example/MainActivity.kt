package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.MonitorWeight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.DateUtils
import com.example.domain.MainTab
import com.example.domain.NutritionCalculator
import com.example.ui.components.DescribeMealSheet
import com.example.ui.components.FoodConfirmSheet
import com.example.ui.components.LocalHaptics
import com.example.ui.components.MacroLensTopBar
import com.example.ui.components.ProvideHaptics
import com.example.ui.components.SavedFoodsSheet
import com.example.ui.components.SavedMealsSheet
import com.example.ui.components.WorkoutLogSheet
import com.example.ui.components.pressScale
import com.example.ui.screens.BarcodeScannerScreen
import com.example.ui.screens.BodyScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LiveVideoFoodScreen
import com.example.ui.screens.LogBottomSheet
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MacroLensTheme
import com.example.ui.theme.MacroTheme
import com.example.ui.viewmodel.MacroLensViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    // Configure Firebase App Check with launch intent before any UI or Firebase calls.
    configureAppCheck(this, intent)

    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
    )
    setContent {
      MacroLensApp()
    }
  }
}

@Composable
private fun MacroLensApp(vm: MacroLensViewModel = viewModel()) {
  val prefs by vm.preferences.collectAsStateWithLifecycle()
  val profile by vm.profile.collectAsStateWithLifecycle()
  val isProfileLoaded by vm.isProfileLoaded.collectAsStateWithLifecycle()
  val aiStatus by vm.aiStatus.collectAsStateWithLifecycle()
  val todayFoods by vm.todayFoodLogs.collectAsStateWithLifecycle()
  val todayWorkouts by vm.todayWorkoutLogs.collectAsStateWithLifecycle()
  val todayWater by vm.todayWater.collectAsStateWithLifecycle()
  val weeklySchedule by vm.weeklySchedule.collectAsStateWithLifecycle()
  val weightReadings by vm.weightReadings.collectAsStateWithLifecycle()
  val savedFoods by vm.savedFoods.collectAsStateWithLifecycle()
  val savedMeals by vm.savedMeals.collectAsStateWithLifecycle()
  val weeklyChart by vm.weeklyChartPoints.collectAsStateWithLifecycle()
  val monthlyChart by vm.monthlyChartPoints.collectAsStateWithLifecycle()
  val weeklyOverview by vm.weeklyOverview.collectAsStateWithLifecycle()
  val coachMessages by vm.coachMessages.collectAsStateWithLifecycle()
  val isCoachLoading by vm.isCoachLoading.collectAsStateWithLifecycle()
  val coachError by vm.coachError.collectAsStateWithLifecycle()

  val pendingEstimate by vm.pendingEstimate.collectAsStateWithLifecycle()
  val editingFoodLog by vm.editingFoodLog.collectAsStateWithLifecycle()
  val isAiLoading by vm.isAiLoading.collectAsStateWithLifecycle()
  val aiError by vm.aiError.collectAsStateWithLifecycle()

  val liveSnapshot by vm.liveSnapshot.collectAsStateWithLifecycle()
  val isLiveBusy by vm.isLiveFrameBusy.collectAsStateWithLifecycle()
  val liveError by vm.liveError.collectAsStateWithLifecycle()

  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(Unit) {
    vm.toastEvents.collect { event ->
      val res = snackbarHostState.showSnackbar(
        message = event.message,
        actionLabel = if (event.message.startsWith("Deleted ")) "Undo" else null,
        duration = SnackbarDuration.Short,
      )
      if (res == SnackbarResult.ActionPerformed) {
        scope.launch { event.onUndo() }
      }
    }
  }

  MacroLensTheme(accentTheme = prefs.accentTheme) {
    ProvideHaptics(enabled = prefs.hapticsEnabled) {
      val haptics = LocalHaptics.current

      if (!isProfileLoaded) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
          contentAlignment = Alignment.Center,
        ) {
          CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        return@ProvideHaptics
      }

      if (profile == null || profile?.onboardingCompleted != true) {
        OnboardingScreen(
          onTestAiConnection = { cb -> vm.testAiConnection(prefs.defaultModel, cb) },
          onComplete = { name, heightCm, weightKg, age, gender, activity, pace, bonus, cheatDays ->
            val targets = NutritionCalculator.calculateTargets(weightKg, heightCm, age, gender, activity, pace)
            val schedule = NutritionCalculator.buildWeeklySchedule(targets, cheatDays, bonus)
            vm.completeOnboarding(name, heightCm, weightKg, age, gender, activity, pace, targets, schedule, bonus)
          },
        )
        return@ProvideHaptics
      }

      var currentTab by remember { mutableStateOf(MainTab.DASHBOARD) }
      var showLogSheet by remember { mutableStateOf(false) }
      var showDescribeSheet by remember { mutableStateOf(false) }
      var showSavedMealsSheet by remember { mutableStateOf(false) }
      var showSavedFoodsSheet by remember { mutableStateOf(false) }
      var savedFoodsFavoritesOnly by remember { mutableStateOf(false) }
      var showWorkoutSheet by remember { mutableStateOf(false) }
      var showSettings by remember { mutableStateOf(false) }
      var showLiveVideo by remember { mutableStateOf(false) }
      var showBarcodeScanner by remember { mutableStateOf(false) }

      val todayIdx = DateUtils.dayOfWeekMondayIndex(DateUtils.todayIso())
      val todaySchedule = weeklySchedule.firstOrNull { it.dayOfWeek == todayIdx }

      // Quick camera photo capture launcher
      val photoCaptureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicturePreview(),
      ) { bitmap ->
        if (bitmap != null) {
          haptics.confirm()
          vm.analyzeFoodImage(bitmap)
        }
      }

      val cameraPermissionForPhoto = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
      ) { granted ->
        if (granted) {
          photoCaptureLauncher.launch(null)
        } else {
          scope.launch { snackbarHostState.showSnackbar("Camera permission is required to snap meals.") }
        }
      }

      // Zero-permission Android Photo Picker (images & video clips)
      val mediaPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
      ) { uri ->
        if (uri != null) {
          val mime = context.contentResolver.getType(uri).orEmpty()
          val isVideo = mime.startsWith("video/")
          haptics.confirm()
          vm.analyzeGalleryMedia(uri, isVideo = isVideo)
        }
      }

      Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
          containerColor = MaterialTheme.colorScheme.background,
          contentWindowInsets = WindowInsets(0, 0, 0, 0),
          snackbarHost = { SnackbarHost(snackbarHostState) },
          topBar = {
            val title = when (currentTab) {
              MainTab.DASHBOARD -> DateUtils.dynamicGreeting(profile?.name.orEmpty())
              MainTab.PROGRESS -> "Progress"
              MainTab.BODY -> "Body"
            }
            MacroLensTopBar(
              title = title,
              onFavoritesClick = {
                savedFoodsFavoritesOnly = true
                showSavedFoodsSheet = true
              },
              onSettingsClick = { showSettings = true },
            )
          },
          floatingActionButton = {
            if (currentTab == MainTab.DASHBOARD) {
              val fabInteraction = remember { MutableInteractionSource() }
              ExtendedFloatingActionButton(
                onClick = {
                  haptics.confirm()
                  showLogSheet = true
                },
                icon = {
                  Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(22.dp))
                },
                text = {
                  Text("Log", style = MaterialTheme.typography.titleMedium)
                },
                containerColor = MacroTheme.colors.fabBlue,
                contentColor = Color.White,
                shape = RoundedCornerShape(18.dp),
                interactionSource = fabInteraction,
                modifier = Modifier
                  .pressScale(fabInteraction, targetScale = 0.94f)
                  .testTag("fab_log_button"),
              )
            }
          },
          bottomBar = {
            NavigationBar(
              containerColor = MacroTheme.colors.navBarBg,
              windowInsets = WindowInsets.navigationBars,
            ) {
              val items = listOf(
                Triple(MainTab.PROGRESS, Icons.Filled.AutoGraph, Icons.Outlined.AutoGraph),
                Triple(MainTab.DASHBOARD, Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
                Triple(MainTab.BODY, Icons.Filled.MonitorWeight, Icons.Outlined.MonitorWeight),
              )
              items.forEach { (tab, activeIcon, inactiveIcon) ->
                val selected = currentTab == tab
                NavigationBarItem(
                  selected = selected,
                  onClick = {
                    if (currentTab != tab) {
                      haptics.tick()
                      currentTab = tab
                    }
                  },
                  icon = {
                    Icon(
                      imageVector = if (selected) activeIcon else inactiveIcon,
                      contentDescription = tab.label,
                    )
                  },
                  label = { Text(tab.label, style = MaterialTheme.typography.labelMedium) },
                  colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onBackground,
                    selectedTextColor = MaterialTheme.colorScheme.onBackground,
                    indicatorColor = MacroTheme.colors.navActivePill,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                  ),
                  modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                )
              }
            }
          },
        ) { innerPadding ->
          AnimatedContent(
            targetState = currentTab,
            modifier = Modifier
              .fillMaxSize()
              .padding(innerPadding),
            transitionSpec = {
              val dir = if (targetState.ordinal > initialState.ordinal) 1 else -1
              (slideInHorizontally(tween(260)) { dir * it / 5 } + fadeIn(tween(200))) togetherWith
                (slideOutHorizontally(tween(220)) { -dir * it / 5 } + fadeOut(tween(160)))
            },
            label = "main_tab_transition",
          ) { tab ->
            when (tab) {
              MainTab.DASHBOARD -> DashboardScreen(
                profile = profile,
                todaySchedule = todaySchedule,
                foodLogs = todayFoods,
                workoutLogs = todayWorkouts,
                waterLog = todayWater,
                onEditFoodLog = { vm.startEditingFoodLog(it) },
                onDeleteFoodLog = { vm.deleteFoodLog(it) },
                onDeleteWorkoutLog = { vm.deleteWorkoutLog(it) },
                onAdjustWater = { vm.adjustWater(it) },
                onToggleCheatDay = { vm.toggleTodayCheatDay() },
              )
              MainTab.PROGRESS -> ProgressScreen(
                weeklyPoints = weeklyChart,
                monthlyPoints = monthlyChart,
                weeklyOverview = weeklyOverview,
                coachMessages = coachMessages,
                isCoachLoading = isCoachLoading,
                coachError = coachError,
                onGenerateInsight = { vm.generateInitialCoachInsight() },
                onSendFollowUp = { vm.sendCoachFollowUp(it) },
                onClearCoachChat = { vm.clearCoachChat() },
              )
              MainTab.BODY -> BodyScreen(
                profile = profile,
                weightReadings = weightReadings,
                weeklySchedule = weeklySchedule,
                weightUnit = prefs.weightUnit,
                onSaveManualTargets = { cal, p, c, f -> vm.saveManualTargets(cal, p, c, f) },
                onSaveBodyBasics = { h, w, act, goal, pace, bonus, cheats, recalc ->
                  vm.saveBodyBasics(h, w, act, goal, pace, bonus, cheats, recalc)
                },
                onAddWeightReading = { date, w -> vm.addWeightReading(date, w) },
                onDeleteWeightReading = { vm.deleteWeightReading(it) },
              )
            }
          }
        }

        // Floating AI Processing Overlay (Photo / Video Clip)
        AnimatedVisibility(
          visible = isAiLoading && !showDescribeSheet && !showBarcodeScanner,
          enter = fadeIn(),
          exit = fadeOut(),
          modifier = Modifier.align(Alignment.Center),
        ) {
          Surface(
            shape = RoundedCornerShape(22.dp),
            color = MacroTheme.colors.cardBg.copy(alpha = 0.96f),
            shadowElevation = 10.dp,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.4.dp)
              Spacer(modifier = Modifier.width(14.dp))
              Column {
                Text("Analyzing with Gemini…", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                Text("Verifying Indian cuisine macros", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
          }
        }

        // Full-Screen Settings Slide-In
        AnimatedVisibility(
          visible = showSettings,
          enter = slideInHorizontally(tween(260)) { it / 2 } + fadeIn(tween(200)),
          exit = slideOutHorizontally(tween(220)) { it / 2 } + fadeOut(tween(160)),
        ) {
          SettingsScreen(
            preferences = prefs,
            profile = profile,
            aiStatus = aiStatus,
            onBack = { showSettings = false },
            onTestAiConnection = { model, cb -> vm.testAiConnection(model, cb) },
            onDefaultModelChange = { vm.setDefaultModel(it) },
            onVideoModelChange = { vm.setVideoModel(it) },
            onSearchGroundingToggle = { vm.setSearchGrounding(it) },
            onLiveIntervalChange = { vm.setLiveVideoInterval(it) },
            onUpdateProfile = { n, a, h, g -> vm.updateProfileBasics(n, a, h, g) },
            onAccentThemeChange = { vm.setAccentTheme(it) },
            onWeightUnitChange = { vm.setWeightUnit(it) },
            onHapticsToggle = { vm.setHapticsEnabled(it) },
            onRebalanceRuleToggle = { vm.setRebalanceFutureOnly(it) },
            onExportBackup = { vm.generateBackupJson() },
            onImportBackup = { vm.restoreBackupJson(it) },
            onResetAllData = {
              showSettings = false
              vm.resetAllData()
            },
          )
        }

        // Full-Screen Live Video Streaming Food Analyzer
        AnimatedVisibility(
          visible = showLiveVideo,
          enter = slideInVertically(tween(280)) { it / 4 } + fadeIn(tween(220)),
          exit = slideOutVertically(tween(240)) { it / 4 } + fadeOut(tween(180)),
        ) {
          LiveVideoFoodScreen(
            snapshot = liveSnapshot,
            isAnalyzingFrame = isLiveBusy,
            liveError = liveError,
            intervalMs = prefs.liveVideoIntervalMs,
            videoModelName = prefs.videoModel.modelId,
            onProcessFrame = { bmp -> vm.processLiveCameraFrame(bmp) },
            onCaptureAndLog = { snap, frame ->
              showLiveVideo = false
              vm.captureLiveSnapshotToConfirm(snap, frame)
              vm.resetLiveSnapshot()
            },
            onClose = {
              showLiveVideo = false
              vm.resetLiveSnapshot()
            },
          )
        }

        // Full-Screen Barcode Scanner
        AnimatedVisibility(
          visible = showBarcodeScanner,
          enter = slideInVertically(tween(260)) { it / 4 } + fadeIn(tween(200)),
          exit = slideOutVertically(tween(220)) { it / 4 } + fadeOut(tween(180)),
        ) {
          BarcodeScannerScreen(
            isLoading = isAiLoading,
            errorMessage = aiError,
            onBarcodeDetected = { code ->
              vm.lookupBarcode(code) { showBarcodeScanner = false }
            },
            onClose = {
              showBarcodeScanner = false
              vm.clearAiError()
            },
          )
        }

        // + Log Bottom Sheet
        if (showLogSheet) {
          LogBottomSheet(
            isTodayCheatDay = todaySchedule?.isCheatDay == true,
            onDismiss = { showLogSheet = false },
            onLiveVideoClick = {
              showLogSheet = false
              showLiveVideo = true
            },
            onPhotoClick = {
              showLogSheet = false
              if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                photoCaptureLauncher.launch(null)
              } else {
                cameraPermissionForPhoto.launch(Manifest.permission.CAMERA)
              }
            },
            onGalleryClick = {
              showLogSheet = false
              mediaPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo),
              )
            },
            onDescribeClick = {
              showLogSheet = false
              vm.clearAiError()
              showDescribeSheet = true
            },
            onScanBarcodeClick = {
              showLogSheet = false
              vm.clearAiError()
              showBarcodeScanner = true
            },
            onSavedMealClick = {
              showLogSheet = false
              showSavedMealsSheet = true
            },
            onSavedFoodClick = {
              showLogSheet = false
              savedFoodsFavoritesOnly = false
              showSavedFoodsSheet = true
            },
            onWorkoutClick = {
              showLogSheet = false
              showWorkoutSheet = true
            },
            onToggleCheatDay = {
              vm.toggleTodayCheatDay()
              showLogSheet = false
            },
          )
        }

        if (showDescribeSheet) {
          DescribeMealSheet(
            isLoading = isAiLoading,
            errorMessage = aiError,
            onDismiss = {
              showDescribeSheet = false
              vm.clearAiError()
            },
            onAnalyze = { desc ->
              vm.analyzeFoodText(desc)
            },
          )
        }

        if (showSavedMealsSheet) {
          SavedMealsSheet(
            meals = savedMeals,
            onDismiss = { showSavedMealsSheet = false },
            onSelectMeal = { meal ->
              vm.logSavedMeal(meal)
              showSavedMealsSheet = false
            },
          )
        }

        if (showSavedFoodsSheet) {
          SavedFoodsSheet(
            foods = savedFoods,
            favoritesOnlyInitial = savedFoodsFavoritesOnly,
            onDismiss = { showSavedFoodsSheet = false },
            onSelectFood = { food, slot ->
              vm.logSavedFood(food, slot)
              showSavedFoodsSheet = false
            },
            onToggleFavorite = { vm.toggleSavedFoodFavorite(it) },
            onAddCustomFood = { n, cat, srv, cal, p, c, f ->
              vm.addCustomSavedFood(n, cat, srv, cal, p, c, f)
            },
          )
        }

        if (showWorkoutSheet) {
          WorkoutLogSheet(
            onDismiss = { showWorkoutSheet = false },
            onSaveWorkout = { title, type, min, steps, burn ->
              vm.logWorkout(title, type, min, steps, burn)
              showWorkoutSheet = false
            },
          )
        }

        // Editable Confirmation Modal (triggered by AI estimate OR tapping an existing log entry)
        if (pendingEstimate != null || editingFoodLog != null) {
          LaunchedEffect(pendingEstimate) {
            if (pendingEstimate != null) showDescribeSheet = false
          }
          FoodConfirmSheet(
            estimate = pendingEstimate,
            editingLog = editingFoodLog,
            onDismiss = {
              vm.clearPendingEstimate()
              vm.cancelEditingFoodLog()
            },
            onSave = { name, serving, cal, p, c, f, slot, notes, srcType, path, sources, saveLib ->
              vm.confirmSaveFood(name, serving, cal, p, c, f, slot, notes, srcType, path, sources, saveLib)
            },
          )
        }

        // Non-blocking error surface for photo/video errors when modal isn't open
        LaunchedEffect(aiError) {
          val msg = aiError
          if (msg != null && !showDescribeSheet && !showBarcodeScanner) {
            snackbarHostState.showSnackbar(msg)
            vm.clearAiError()
          }
        }
      }
    }
  }
}
