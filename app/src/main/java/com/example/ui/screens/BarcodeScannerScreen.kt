package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.components.LocalHaptics
import com.example.ui.theme.MacroTheme
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors

@OptIn(ExperimentalGetImage::class)
@Composable
fun BarcodeScannerScreen(
  isLoading: Boolean,
  errorMessage: String?,
  onBarcodeDetected: (String) -> Unit,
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
  ) { granted -> hasCameraPermission = granted }

  LaunchedEffect(Unit) {
    if (!hasCameraPermission) permissionLauncher.launch(Manifest.permission.CAMERA)
  }

  var detectedCode by remember { mutableStateOf<String?>(null) }
  var manualCode by remember { mutableStateOf("") }
  val executor = remember { Executors.newSingleThreadExecutor() }
  val scanner = remember { BarcodeScanning.getClient() }

  DisposableEffect(Unit) {
    onDispose {
      scanner.close()
      executor.shutdown()
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
  ) {
    if (hasCameraPermission) {
      AndroidView(
        factory = { ctx ->
          val previewView = PreviewView(ctx)
          val providerFuture = ProcessCameraProvider.getInstance(ctx)
          providerFuture.addListener({
            val cameraProvider = runCatching { providerFuture.get() }.getOrNull() ?: return@addListener
            val preview = Preview.Builder().build().also {
              it.surfaceProvider = previewView.surfaceProvider
            }
            val analysis = ImageAnalysis.Builder()
              .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
              .build()
            analysis.setAnalyzer(executor) { imageProxy ->
              val mediaImage = imageProxy.image
              if (mediaImage != null && detectedCode == null && !isLoading) {
                val inputImage = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                scanner.process(inputImage)
                  .addOnSuccessListener { barcodes ->
                    val raw = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue
                    if (raw != null && detectedCode == null) {
                      detectedCode = raw
                      haptics.confirm()
                      onBarcodeDetected(raw)
                    }
                  }
                  .addOnCompleteListener { imageProxy.close() }
              } else {
                imageProxy.close()
              }
            }
            runCatching {
              cameraProvider.unbindAll()
              cameraProvider.bindToLifecycle(
                lifecycleOwner,
                CameraSelector.DEFAULT_BACK_CAMERA,
                preview,
                analysis,
              )
            }
          }, ContextCompat.getMainExecutor(ctx))
          previewView
        },
        modifier = Modifier.fillMaxSize(),
      )

      // Scan frame reticle
      Box(
        modifier = Modifier
          .align(Alignment.Center)
          .padding(bottom = 120.dp)
          .width(260.dp)
          .height(150.dp)
          .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(20.dp)),
      )
    } else {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        Icon(Icons.Filled.QrCodeScanner, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(56.dp))
        Spacer(modifier = Modifier.height(14.dp))
        Text("Scan packaged food barcodes", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          "Grant camera access to scan live, or type the barcode number manually below.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(
          onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
          shape = RoundedCornerShape(50),
        ) { Text("Allow camera") }
      }
    }

    // Top close button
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
          .background(Color.Black.copy(alpha = 0.55f))
          .testTag("barcode_close_button"),
      ) {
        Icon(Icons.Filled.Close, contentDescription = "Close scanner", tint = Color.White)
      }
      Surface(shape = RoundedCornerShape(50), color = Color.Black.copy(alpha = 0.6f)) {
        Text(
          text = "Scan barcode",
          style = MaterialTheme.typography.labelLarge,
          color = Color.White,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        )
      }
      Spacer(modifier = Modifier.size(48.dp))
    }

    // Bottom manual barcode lookup panel
    Surface(
      shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
      color = MacroTheme.colors.cardBg,
      modifier = Modifier
        .fillMaxWidth()
        .align(Alignment.BottomCenter),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .navigationBarsPadding()
          .padding(20.dp),
      ) {
        Text(
          text = "Open Food Facts + Gemini Lookup",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(6.dp))
        if (errorMessage != null) {
          Text(
            text = errorMessage,
            style = MaterialTheme.typography.bodySmall,
            color = MacroTheme.colors.danger,
          )
          Spacer(modifier = Modifier.height(8.dp))
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedTextField(
            value = manualCode,
            onValueChange = { manualCode = it.filter { c -> c.isDigit() } },
            label = { Text("Enter barcode number") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = MaterialTheme.colorScheme.primary,
              unfocusedBorderColor = MacroTheme.colors.inputBorder,
              focusedContainerColor = MacroTheme.colors.inputBg,
              unfocusedContainerColor = MacroTheme.colors.inputBg,
            ),
            modifier = Modifier
              .weight(1f)
              .testTag("manual_barcode_input"),
          )
          Button(
            onClick = {
              if (manualCode.isNotBlank()) {
                haptics.click()
                onBarcodeDetected(manualCode)
              }
            },
            enabled = !isLoading && manualCode.length >= 6,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            modifier = Modifier
              .height(54.dp)
              .testTag("barcode_lookup_button"),
          ) {
            if (isLoading) {
              CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
            } else {
              Icon(Icons.Filled.Search, contentDescription = "Lookup barcode")
            }
          }
        }
      }
    }
  }
}
