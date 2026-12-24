package com.example.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.HeartBlue

class HapticsController(
  private val view: View?,
  private val enabled: Boolean,
) {
  fun tick() {
    if (!enabled || view == null) return
    val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
      HapticFeedbackConstants.TEXT_HANDLE_MOVE
    } else {
      HapticFeedbackConstants.CLOCK_TICK
    }
    view.performHapticFeedback(constant)
  }

  fun click() {
    if (!enabled || view == null) return
    view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
  }

  fun confirm() {
    if (!enabled || view == null) return
    val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      HapticFeedbackConstants.CONFIRM
    } else {
      HapticFeedbackConstants.LONG_PRESS
    }
    view.performHapticFeedback(constant)
  }

  fun reject() {
    if (!enabled || view == null) return
    val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      HapticFeedbackConstants.REJECT
    } else {
      HapticFeedbackConstants.LONG_PRESS
    }
    view.performHapticFeedback(constant)
  }
}

val LocalHaptics = staticCompositionLocalOf { HapticsController(null, false) }

@Composable
fun ProvideHaptics(enabled: Boolean, content: @Composable () -> Unit) {
  val view = LocalView.current
  val controller = remember(view, enabled) { HapticsController(view, enabled) }
  CompositionLocalProvider(LocalHaptics provides controller, content = content)
}

/**
 * Tactile spring press-scale micro-interaction without consuming downstream click events.
 */
fun Modifier.pressScale(
  interactionSource: MutableInteractionSource,
  targetScale: Float = 0.96f,
): Modifier = composed {
  val pressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (pressed) targetScale else 1f,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessMedium,
    ),
    label = "press_scale",
  )
  this.graphicsLayer {
    scaleX = scale
    scaleY = scale
  }
}

@Composable
fun AnimatedCounterText(
  targetValue: Int,
  style: TextStyle,
  color: Color = MaterialTheme.colorScheme.onBackground,
  suffix: String = "",
  prefix: String = "",
  modifier: Modifier = Modifier,
) {
  val animated by animateIntAsState(
    targetValue = targetValue,
    animationSpec = tween(durationMillis = 520),
    label = "counter_roll",
  )
  Text(
    text = "$prefix$animated$suffix",
    style = style.copy(fontFeatureSettings = "tnum"),
    color = color,
    maxLines = 1,
    modifier = modifier,
  )
}

@Composable
fun MacroLensTopBar(
  title: String,
  onFavoritesClick: () -> Unit,
  onSettingsClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptics = LocalHaptics.current
  Row(
    modifier = modifier
      .fillMaxWidth()
      .statusBarsPadding()
      .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.weight(1f),
    ) {
      Box(
        modifier = Modifier
          .size(34.dp)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.onBackground),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Filled.NearMe,
          contentDescription = "MacroLens logo",
          tint = MaterialTheme.colorScheme.background,
          modifier = Modifier.size(20.dp),
        )
      }
      Spacer(modifier = Modifier.width(14.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onBackground,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
      IconButton(
        onClick = {
          haptics.click()
          onFavoritesClick()
        },
        modifier = Modifier.testTag("top_favorites_button"),
      ) {
        Icon(
          imageVector = Icons.Filled.Favorite,
          contentDescription = "Saved favorites",
          tint = HeartBlue,
          modifier = Modifier.size(24.dp),
        )
      }
      IconButton(
        onClick = {
          haptics.click()
          onSettingsClick()
        },
        modifier = Modifier.testTag("top_settings_button"),
      ) {
        Icon(
          imageVector = Icons.Filled.Settings,
          contentDescription = "Settings",
          tint = MaterialTheme.colorScheme.onBackground,
          modifier = Modifier.size(24.dp),
        )
      }
    }
  }
}
