package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.domain.LiveVisionSnapshot
import com.example.ui.components.AnimatedCounterText
import com.example.ui.components.LocalHaptics
import com.example.ui.theme.MacroTheme
import java.util.concurrent.Executors

@Composable
fun LiveVideoFoodScreen(
  snapshot: LiveVisionSnapshot?,
  isAnalyzingFrame: Boolean,
  liveError: String?,
  intervalMs: Int,
  videoModelName: String,
  onProcessFrame: (Bitmap) -> Unit,
  onCaptureAndLog: (LiveVisionSnapshot, Bitmap?) -> Unit,
  onClose: () -> Unit,
) {
  BackHandler { onClose() }
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val haptics = LocalHaptics.current

  var hasCameraPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED,
    )
  }
  val permissionLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission(),
  ) { granted ->
    hasCameraPermission = granted
  }

  LaunchedEffect(Unit) {
    if (!hasCameraPermission) {
      permissionLauncher.launch(Manifest.permission.CAMERA)
    }
  }

  var isPaused by remember { mutableStateOf(false) }
  var latestFrameBitmap by remember { mutableStateOf<Bitmap?>(null) }
  var lastDispatchMs by remember { mutableLongStateOf(0L) }
  val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

  DisposableEffect(Unit) {
    onDispose { analysisExecutor.shutdown() }
  }

  // Pulsing dot for LIVE indicator
  val pulseTransition = rememberInfiniteTransition(label = "live_pulse")
  val pulseAlpha by pulseTransition.animateFloat(
    initialValue = 1f,
    targetValue = 0.25f,
    animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
    label = "pulse_alpha",
  )

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color.Black),
  ) {
    if (!hasCameraPermission) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .background(MaterialTheme.colorScheme.background)
          .padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Box(
          modifier = Modifier
            .size(64.dp)
            .clip(CircleShape)
            .background(MacroTheme.colors.fabBlue.copy(alpha = 0.2f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.CameraAlt,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(32.dp),
          )
        }
        Spacer(modifier = Modifier.height(18.dp))
        Text(
          text = "Camera access needed",
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = "Point your phone camera at any meal so Gemini Vision can identify ingredients and estimate macros live.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(22.dp))
        Button(
          onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
          shape = RoundedCornerShape(50),
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
          modifier = Modifier.height(50.dp),
        ) {
          Text("Grant camera permission")
        }
        Spacer(modifier = Modifier.height(10.dp))
        Button(
          onClick = onClose,
          colors = ButtonDefaults.buttonColors(containerColor = MacroTheme.colors.inputBg, contentColor = MaterialTheme.colorScheme.onBackground),
          shape = RoundedCornerShape(50),
        ) {
          Text("Go back")
        }
      }
      return@Box
    }

    // Live CameraX Preview + Frame Analysis
    AndroidView(
      factory = { ctx ->
        val previewView = PreviewView(ctx).apply {
          scaleType = PreviewView.ScaleType.FILL_CENTER
        }
        val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
        cameraProviderFuture.addListener({
          val cameraProvider = runCatching { cameraProviderFuture.get() }.getOrNull() ?: return@addListener
          val preview = Preview.Builder().build().also {
            it.surfaceProvider = previewView.surfaceProvider
          }
          val imageAnalysis = ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
          imageAnalysis.setAnalyzer(analysisExecutor) { imageProxy ->
            try {
              val now = System.currentTimeMillis()
              if (!isPaused && (now - lastDispatchMs >= intervalMs)) {
                val rawBmp = imageProxy.toBitmap()
                val rotated = rotateBitmapIfNeeded(rawBmp, imageProxy.imageInfo.rotationDegrees)
                latestFrameBitmap = rotated
                lastDispatchMs = now
                onProcessFrame(rotated)
              }
            } catch (_: Exception) {
              // Ignore transient frame conversion issues
            } finally {
              imageProxy.close()
            }
          }
          runCatching {
            cameraProvider.unbindAll()
            cameraProvider.bindToLifecycle(
              lifecycleOwner,
              CameraSelector.DEFAULT_BACK_CAMERA,
              preview,
              imageAnalysis,
            )
          }
        }, ContextCompat.getMainExecutor(ctx))
        previewView
      },
      modifier = Modifier.fillMaxSize(),
    )

    // Subtle top & bottom gradient scrims for crisp legibility
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(140.dp)
        .align(Alignment.TopCenter)
        .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent))),
    )
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(340.dp)
        .align(Alignment.BottomCenter)
        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f)))),
    )

    // Viewfinder corner guides
    Box(
      modifier = Modifier
        .align(Alignment.Center)
        .padding(bottom = 140.dp)
        .size(230.dp)
        .border(1.5.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(28.dp)),
    )

    // Top Control HUD
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .statusBarsPadding()
        .padding(horizontal = 16.dp, vertical = 12.dp)
        .align(Alignment.TopCenter),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      IconButton(
        onClick = {
          haptics.tick()
          onClose()
        },
        modifier = Modifier
          .clip(CircleShape)
          .background(Color.Black.copy(alpha = 0.52f))
          .testTag("live_video_close_button"),
      ) {
        Icon(Icons.Filled.Close, contentDescription = "Close live scanner", tint = Color.White)
      }

      Surface(
        shape = RoundedCornerShape(50),
        color = Color.Black.copy(alpha = 0.62f),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier = Modifier
              .size(8.dp)
              .alpha(if (isPaused) 1f else pulseAlpha)
              .clip(CircleShape)
              .background(if (isPaused) MacroTheme.colors.fats else Color(0xFFEF4444)),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = if (isPaused) "PAUSED" else "LIVE · $videoModelName",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
          )
          if (isAnalyzingFrame && !isPaused) {
            Spacer(modifier = Modifier.width(8.dp))
            CircularProgressIndicator(
              modifier = Modifier.size(12.dp),
              strokeWidth = 1.8.dp,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }

      IconButton(
        onClick = {
          haptics.tick()
          isPaused = !isPaused
        },
        modifier = Modifier
          .clip(CircleShape)
          .background(Color.Black.copy(alpha = 0.52f))
          .testTag("live_video_pause_button"),
      ) {
        Icon(
          imageVector = if (isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
          contentDescription = if (isPaused) "Resume live scanning" else "Pause live scanning",
          tint = Color.White,
        )
      }
    }

    // Bottom Live Nutrition HUD Overlay
    Surface(
      shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
      color = MacroTheme.colors.cardBg.copy(alpha = 0.94f),
      modifier = Modifier
        .fillMaxWidth()
        .align(Alignment.BottomCenter),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .navigationBarsPadding()
          .padding(horizontal = 20.dp, vertical = 18.dp),
      ) {
        AnimatedContent(
          targetState = snapshot?.mealTitle ?: "Point camera at your meal…",
          transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
          label = "live_title",
        ) { title ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = title,
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onBackground,
              modifier = Modifier.weight(1f),
            )
            if (snapshot != null && snapshot.confidence > 0.0) {
              Surface(
                shape = RoundedCornerShape(50),
                color = MacroTheme.colors.carbs.copy(alpha = 0.16f),
              ) {
                Text(
                  text = "${(snapshot.confidence * 100).toInt()}% match",
                  style = MaterialTheme.typography.labelSmall,
                  color = MacroTheme.colors.carbs,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
            }
          }
        }

        if (liveError != null) {
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = liveError,
            style = MaterialTheme.typography.bodySmall,
            color = MacroTheme.colors.danger,
          )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Live Totals Bar
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          LiveMacroBadge("Calories", snapshot?.totalCalories ?: 0, "kcal", MaterialTheme.colorScheme.primary)
          LiveMacroBadge("Protein", snapshot?.totalProtein?.toInt() ?: 0, "g", MacroTheme.colors.protein)
          LiveMacroBadge("Carbs", snapshot?.totalCarbs?.toInt() ?: 0, "g", MacroTheme.colors.carbs)
          LiveMacroBadge("Fats", snapshot?.totalFats?.toInt() ?: 0, "g", MacroTheme.colors.fats)
        }

        // Detected Ingredient Chips
        AnimatedVisibility(visible = snapshot != null && snapshot.ingredients.isNotEmpty()) {
          Column {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              snapshot?.ingredients.orEmpty().forEach { ing ->
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = MacroTheme.colors.inputBg,
                ) {
                  Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                    Text(
                      text = ing.name,
                      style = MaterialTheme.typography.labelMedium,
                      color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                      text = "${ing.portion} · ${ing.calories} kcal",
                      style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }
          }
        }

        if (!snapshot?.notes.isNullOrBlank()) {
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = snapshot?.notes.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
          )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
          onClick = {
            haptics.confirm()
            val toSave = snapshot ?: return@Button
            isPaused = true
            onCaptureAndLog(toSave, latestFrameBitmap)
          },
          enabled = snapshot != null && snapshot.totalCalories > 0,
          shape = RoundedCornerShape(50),
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("live_video_capture_button"),
        ) {
          Text(
            text = if (snapshot != null && snapshot.totalCalories > 0) {
              "Freeze & Log (${snapshot.totalCalories} kcal)"
            } else {
              "Waiting for meal detection…"
            },
            style = MaterialTheme.typography.titleMedium,
          )
        }
      }
    }
  }
}

@Composable
private fun LiveMacroBadge(
  label: String,
  value: Int,
  unit: String,
  accent: Color,
) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    AnimatedCounterText(
      targetValue = value,
      suffix = " $unit",
      style = MaterialTheme.typography.titleMedium,
      color = accent,
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

private fun rotateBitmapIfNeeded(bitmap: Bitmap, rotationDegrees: Int): Bitmap {
  if (rotationDegrees == 0) return bitmap
  val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
  return runCatching {
    Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
  }.getOrDefault(bitmap)
}
