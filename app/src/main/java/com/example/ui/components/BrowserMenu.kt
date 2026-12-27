package com.example.ui.components

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalPandaFoxColors
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.PandaFoxMotion
import com.example.ui.theme.bouncyPress

/**
 * Translucent Arctic Fox frosted-glass three-dot overflow menu with a soft
 * spring scale-and-fade entrance/exit anchored to the overflow button.
 */
@Composable
fun BrowserMenuOverlay(
  visible: Boolean,
  showHistory: Boolean,
  showBookmarks: Boolean,
  showDownloads: Boolean,
  onDismiss: () -> Unit,
  onNewTab: () -> Unit,
  onHistory: () -> Unit,
  onBookmarks: () -> Unit,
  onDownloads: () -> Unit,
  onSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val arcticColors = LocalPandaFoxColors.current
  val reduceMotion = LocalReduceMotion.current
  val isDark = arcticColors.isDark
  val supportsBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

  val glassBackground = when {
    isDark && supportsBlur -> arcticColors.frostedMenuSurface.copy(alpha = 0.80f)
    isDark -> arcticColors.frostedMenuSurface.copy(alpha = 0.94f)
    supportsBlur -> arcticColors.frostedMenuSurface.copy(alpha = 0.84f)
    else -> arcticColors.frostedMenuSurface.copy(alpha = 0.96f)
  }

  val specularBorder = Brush.linearGradient(
    colors = if (isDark) {
      listOf(Color(0xFF83B9E8).copy(alpha = 0.30f), Color(0xFF35495C).copy(alpha = 0.55f))
    } else {
      listOf(Color.White.copy(alpha = 0.90f), Color(0xFFD5DFEA).copy(alpha = 0.65f))
    },
  )

  val shape = RoundedCornerShape(18.dp)
  val hasMiddleSection = showHistory || showBookmarks || showDownloads

  Box(modifier = modifier.fillMaxSize()) {
    AnimatedVisibility(
      visible = visible,
      enter = fadeIn(animationSpec = PandaFoxMotion.microTween(reduceMotion)),
      exit = fadeOut(animationSpec = PandaFoxMotion.microTween(reduceMotion, durationMs = 130)),
    ) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(Color(0xFF0E1822).copy(alpha = if (isDark) 0.34f else 0.14f))
          .clickable(
            indication = null,
            interactionSource = remember { MutableInteractionSource() },
            onClick = onDismiss,
          ),
      )
    }

    AnimatedVisibility(
      visible = visible,
      enter = fadeIn(animationSpec = PandaFoxMotion.microTween(reduceMotion, durationMs = 140)) + scaleIn(
        initialScale = 0.88f,
        transformOrigin = TransformOrigin(0.95f, 0f),
        animationSpec = PandaFoxMotion.bouncyFloatSpring(reduceMotion),
      ),
      exit = fadeOut(animationSpec = PandaFoxMotion.microTween(reduceMotion, durationMs = 120)) + scaleOut(
        targetScale = 0.93f,
        transformOrigin = TransformOrigin(0.95f, 0f),
        animationSpec = PandaFoxMotion.microTween(reduceMotion, durationMs = 120),
      ),
      modifier = Modifier
        .align(Alignment.TopEnd)
        .statusBarsPadding()
        .padding(top = 8.dp, end = 10.dp),
    ) {
      Column(
        modifier = Modifier
          .width(224.dp)
          .shadow(elevation = 16.dp, shape = shape, clip = false)
          .clip(shape)
          .background(glassBackground)
          .border(width = 1.dp, brush = specularBorder, shape = shape)
          .clickable(
            indication = null,
            interactionSource = remember { MutableInteractionSource() },
            onClick = {},
          )
          .padding(vertical = 6.dp)
          .testTag("frosted_browser_menu"),
      ) {
        FrostedMenuItem(
          icon = Icons.Outlined.AddBox,
          label = stringResource(R.string.action_new_tab),
          onClick = onNewTab,
          testTag = "menu_new_tab_button",
        )
        if (hasMiddleSection) {
          HorizontalDivider(
            modifier = Modifier.padding(vertical = 4.dp),
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
          )
          if (showHistory) {
            FrostedMenuItem(
              icon = Icons.Outlined.History,
              label = stringResource(R.string.action_history),
              onClick = onHistory,
              testTag = "menu_history_button",
            )
          }
          if (showBookmarks) {
            FrostedMenuItem(
              icon = Icons.Outlined.BookmarkBorder,
              label = stringResource(R.string.action_bookmarks),
              onClick = onBookmarks,
              testTag = "menu_bookmarks_button",
            )
          }
          if (showDownloads) {
            FrostedMenuItem(
              icon = Icons.Outlined.Download,
              label = stringResource(R.string.action_downloads),
              onClick = onDownloads,
              testTag = "menu_downloads_button",
            )
          }
        }
        HorizontalDivider(
          modifier = Modifier.padding(vertical = 4.dp),
          thickness = 0.5.dp,
          color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
        )
        FrostedMenuItem(
          icon = Icons.Outlined.Settings,
          label = stringResource(R.string.action_settings),
          onClick = onSettings,
          testTag = "menu_settings_button",
        )
      }
    }
  }
}

@Composable
private fun FrostedMenuItem(
  icon: ImageVector,
  label: String,
  onClick: () -> Unit,
  testTag: String,
) {
  val interactionSource = remember { MutableInteractionSource() }
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .height(48.dp)
      .bouncyPress(interactionSource = interactionSource, pressedScale = 0.97f)
      .clickable(
        interactionSource = interactionSource,
        indication = ripple(),
        onClick = onClick,
      )
      .padding(horizontal = 16.dp)
      .testTag(testTag),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.size(20.dp),
    )
    Spacer(modifier = Modifier.width(14.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.bodyLarge,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}
