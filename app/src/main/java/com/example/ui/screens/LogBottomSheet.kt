package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.LocalHaptics
import com.example.ui.components.pressScale
import com.example.ui.theme.MacroTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogBottomSheet(
  isTodayCheatDay: Boolean,
  onDismiss: () -> Unit,
  onLiveVideoClick: () -> Unit,
  onPhotoClick: () -> Unit,
  onGalleryClick: () -> Unit,
  onDescribeClick: () -> Unit,
  onScanBarcodeClick: () -> Unit,
  onSavedMealClick: () -> Unit,
  onSavedFoodClick: () -> Unit,
  onWorkoutClick: () -> Unit,
  onToggleCheatDay: () -> Unit,
) {
  val haptics = LocalHaptics.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MacroTheme.colors.cardBg,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    dragHandle = {
      Box(
        modifier = Modifier
          .padding(top = 14.dp, bottom = 8.dp)
          .width(42.dp)
          .height(4.dp)
          .clip(RoundedCornerShape(2.dp))
          .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)),
      )
    },
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .navigationBarsPadding()
        .padding(horizontal = 20.dp)
        .padding(bottom = 20.dp),
    ) {
      Text(
        text = "Log",
        style = MaterialTheme.typography.headlineLarge,
        color = MaterialTheme.colorScheme.onBackground,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = "Pick what you're tracking — food options use AI when configured.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Spacer(modifier = Modifier.height(18.dp))
      Text(
        text = "Food",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
      )
      Spacer(modifier = Modifier.height(10.dp))

      // Featured Live Video Streaming Food Analysis banner card
      val liveInteraction = remember { MutableInteractionSource() }
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = MacroTheme.colors.inputBg,
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(20.dp))
          .border(
            width = 1.dp,
            brush = Brush.horizontalGradient(
              colors = listOf(MacroTheme.colors.fabBlue.copy(alpha = 0.8f), MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)),
            ),
            shape = RoundedCornerShape(20.dp),
          )
          .pressScale(liveInteraction)
          .clickable(interactionSource = liveInteraction, indication = null) {
            haptics.confirm()
            onLiveVideoClick()
          }
          .testTag("log_live_video_card"),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .background(
              Brush.horizontalGradient(
                colors = listOf(
                  MacroTheme.colors.fabBlue.copy(alpha = 0.24f),
                  MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                ),
              ),
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MacroTheme.colors.fabBlue),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Filled.Videocam,
                contentDescription = "Live Video Analysis",
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(22.dp),
              )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
              Text(
                text = "Live video scan",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
              )
              Text(
                text = "Real-time ingredients & macros",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }
          Surface(
            shape = RoundedCornerShape(50),
            color = MacroTheme.colors.fabBlue.copy(alpha = 0.35f),
          ) {
            Text(
              text = "LIVE",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      // 2-Column Food Grid matching Screenshot 2
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        LogActionTile(
          icon = Icons.Filled.CameraAlt,
          title = "Photo",
          subtitle = "Snap a meal",
          testTag = "log_photo_tile",
          onClick = {
            haptics.click()
            onPhotoClick()
          },
          modifier = Modifier.weight(1f),
        )
        LogActionTile(
          icon = Icons.Filled.PhotoLibrary,
          title = "Gallery",
          subtitle = "Photo or video",
          testTag = "log_gallery_tile",
          onClick = {
            haptics.click()
            onGalleryClick()
          },
          modifier = Modifier.weight(1f),
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        LogActionTile(
          icon = Icons.Filled.Edit,
          title = "Describe",
          subtitle = "Type it loosely",
          testTag = "log_describe_tile",
          onClick = {
            haptics.click()
            onDescribeClick()
          },
          modifier = Modifier.weight(1f),
        )
        LogActionTile(
          icon = Icons.Filled.QrCodeScanner,
          title = "Scan barcode",
          subtitle = "Packaged food",
          testTag = "log_barcode_tile",
          onClick = {
            haptics.click()
            onScanBarcodeClick()
          },
          modifier = Modifier.weight(1f),
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        LogActionTile(
          icon = Icons.Filled.Bookmark,
          title = "Saved meal",
          subtitle = "One tap",
          testTag = "log_saved_meal_tile",
          onClick = {
            haptics.click()
            onSavedMealClick()
          },
          modifier = Modifier.weight(1f),
        )
        LogActionTile(
          icon = Icons.Filled.Restaurant,
          title = "Saved food",
          subtitle = "From library",
          testTag = "log_saved_food_tile",
          onClick = {
            haptics.click()
            onSavedFoodClick()
          },
          modifier = Modifier.weight(1f),
        )
      }

      Spacer(modifier = Modifier.height(18.dp))
      Text(
        text = "Activity",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
      )
      Spacer(modifier = Modifier.height(10.dp))

      val workoutInteraction = remember { MutableInteractionSource() }
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = MacroTheme.colors.inputBg,
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(20.dp))
          .pressScale(workoutInteraction)
          .clickable(interactionSource = workoutInteraction, indication = null) {
            haptics.click()
            onWorkoutClick()
          }
          .testTag("log_workout_tile"),
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.FitnessCenter,
            contentDescription = "Workout",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
          )
          Spacer(modifier = Modifier.height(10.dp))
          Text(
            text = "Workout",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = "Gym, cardio, or 7k–10k steps",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      // Quick Cheat Meal / Day Rebalance Toggle
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isTodayCheatDay) MacroTheme.colors.cheat.copy(alpha = 0.2f) else MacroTheme.colors.secondaryCardBg,
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(18.dp))
          .clickable {
            haptics.confirm()
            onToggleCheatDay()
          }
          .testTag("log_cheat_day_toggle"),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 13.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.Celebration,
              contentDescription = null,
              tint = if (isTodayCheatDay) MacroTheme.colors.cheat else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Text(
                text = if (isTodayCheatDay) "Today is a Cheat Day" else "Mark today as Cheat Day",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground,
              )
              Text(
                text = "Auto-rebalances remaining days this week",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          Text(
            text = if (isTodayCheatDay) "ON" else "OFF",
            style = MaterialTheme.typography.labelLarge,
            color = if (isTodayCheatDay) MacroTheme.colors.cheat else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
private fun LogActionTile(
  icon: ImageVector,
  title: String,
  subtitle: String,
  testTag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val interactionSource = remember { MutableInteractionSource() }
  Surface(
    shape = RoundedCornerShape(20.dp),
    color = MacroTheme.colors.inputBg,
    modifier = modifier
      .clip(RoundedCornerShape(20.dp))
      .pressScale(interactionSource)
      .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
      .testTag(testTag),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 18.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = title,
        tint = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.size(24.dp),
      )
      Spacer(modifier = Modifier.height(14.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
        maxLines = 1,
      )
      Spacer(modifier = Modifier.height(3.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
      )
    }
  }
}
