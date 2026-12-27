package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.BouncyIconButton
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.PandaFoxMotion
import com.example.ui.theme.bouncyPress

/**
 * Single-row unified Arctic Fox browser toolbar containing every control
 * in one horizontal row from left to right:
 *   Back · Forward · Home (optional) · Address/Search field · Reload/Stop · Tab counter · Menu
 *
 * Uses subtle spring press-down feedback, smooth focus expansion, animated icon/tab swaps,
 * and a fluid GPU-rendered progress bar with gentle shimmer while loading.
 */
@Composable
fun BrowserToolbar(
  currentUrl: String,
  displayHost: String,
  isSecure: Boolean,
  isLoading: Boolean,
  progress: Int,
  canGoBack: Boolean,
  canGoForward: Boolean,
  isBookmarked: Boolean,
  showHomeButton: Boolean,
  showBookmarkButton: Boolean,
  tabCount: Int,
  onBack: () -> Unit,
  onForward: () -> Unit,
  onReloadOrStop: () -> Unit,
  onHome: () -> Unit,
  onToggleBookmark: () -> Unit,
  onTabsClick: () -> Unit,
  onMenuClick: () -> Unit,
  onSubmitAddress: (String) -> Unit,
  modifier: Modifier = Modifier,
  onAddressFocusChanged: (Boolean) -> Unit = {},
) {
  val focusManager = LocalFocusManager.current
  val reduceMotion = LocalReduceMotion.current
  var isAddressFocused by remember { mutableStateOf(false) }

  Surface(
    modifier = modifier.fillMaxWidth(),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 0.dp,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .statusBarsPadding(),
    ) {
      BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val isVeryNarrow = maxWidth < 390.dp
        val isCompact = maxWidth < 600.dp
        val outerHorizontalPadding = when {
          isVeryNarrow -> 2.dp
          isCompact -> 4.dp
          else -> 8.dp
        }
        val addressHorizontalPadding = when {
          isAddressFocused -> 6.dp
          isVeryNarrow -> 0.dp
          isCompact -> 2.dp
          else -> 6.dp
        }
        val iconSize = if (isVeryNarrow) 19.dp else 20.dp
        val allowInlineBookmarkWhenUnfocused = maxWidth >= 520.dp

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .padding(horizontal = outerHorizontalPadding)
            .animateContentSize(animationSpec = PandaFoxMotion.layoutSizeSpring(reduceMotion)),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (isAddressFocused) {
            BouncyIconButton(
              onClick = { focusManager.clearFocus() },
              modifier = Modifier.testTag("address_exit_edit_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.action_back),
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(iconSize),
              )
            }
          } else {
            BackButton(enabled = canGoBack, iconSize = iconSize, onClick = onBack)
            ForwardButton(enabled = canGoForward, iconSize = iconSize, onClick = onForward)
            if (showHomeButton) {
              HomeButton(iconSize = iconSize, onClick = onHome)
            }
          }

          AddressBar(
            currentUrl = currentUrl,
            displayHost = displayHost,
            isSecure = isSecure,
            isBookmarked = isBookmarked,
            showBookmarkButton = showBookmarkButton,
            allowInlineBookmarkWhenUnfocused = allowInlineBookmarkWhenUnfocused,
            isFocused = isAddressFocused,
            onFocusChanged = { focused ->
              isAddressFocused = focused
              onAddressFocusChanged(focused)
            },
            onToggleBookmark = onToggleBookmark,
            onSubmit = onSubmitAddress,
            modifier = Modifier
              .weight(1f)
              .padding(
                start = addressHorizontalPadding,
                end = if (isAddressFocused) 8.dp else addressHorizontalPadding,
              ),
          )

          if (!isAddressFocused) {
            ReloadStopButton(
              isLoading = isLoading,
              iconSize = iconSize,
              reduceMotion = reduceMotion,
              onClick = onReloadOrStop,
            )
            TabCounterButton(
              tabCount = tabCount,
              reduceMotion = reduceMotion,
              onClick = onTabsClick,
              modifier = Modifier.testTag("nav_tabs_button"),
            )
            MenuButton(iconSize = iconSize, onClick = onMenuClick)
          }
        }
      }

      ToolbarProgressBar(
        isLoading = isLoading,
        progress = progress,
        reduceMotion = reduceMotion,
      )
    }
  }
}

@Composable
private fun ToolbarProgressBar(
  isLoading: Boolean,
  progress: Int,
  reduceMotion: Boolean,
) {
  val animatedProgress by animateFloatAsState(
    targetValue = if (isLoading) (progress / 100f).coerceIn(0.08f, 1f) else 1f,
    animationSpec = PandaFoxMotion.navTween(reduceMotion, durationMs = 200),
    label = "page_load_progress",
  )
  val barAlpha by animateFloatAsState(
    targetValue = if (isLoading) 1f else 0f,
    animationSpec = PandaFoxMotion.microTween(reduceMotion, durationMs = 180),
    label = "page_load_alpha",
  )
  val accentColor = MaterialTheme.colorScheme.primary

  val shimmerOffset = if (isLoading && !reduceMotion) {
    val transition = rememberInfiniteTransition(label = "progress_shimmer")
    transition.animateFloat(
      initialValue = -0.35f,
      targetValue = 1.2f,
      animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = 1050, easing = LinearEasing),
        repeatMode = RepeatMode.Restart,
      ),
      label = "shimmer_x",
    ).value
  } else {
    -1f
  }

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .height(2.dp),
  ) {
    HorizontalDivider(
      modifier = Modifier.align(Alignment.BottomCenter),
      thickness = 0.5.dp,
      color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
    )
    if (barAlpha > 0.01f) {
      Canvas(
        modifier = Modifier
          .fillMaxWidth()
          .height(2.dp)
          .align(Alignment.CenterStart),
      ) {
        val barWidth = size.width * animatedProgress.coerceIn(0f, 1f)
        if (barWidth <= 0f) return@Canvas
        val baseColor = accentColor.copy(alpha = barAlpha)
        drawRect(
          color = baseColor,
          topLeft = Offset.Zero,
          size = Size(barWidth, size.height),
        )
        if (shimmerOffset > -0.5f) {
          val glintWidth = (barWidth * 0.35f).coerceAtLeast(36f)
          val glintCenter = barWidth * shimmerOffset
          drawRect(
            brush = Brush.horizontalGradient(
              colors = listOf(
                Color.Transparent,
                Color.White.copy(alpha = 0.48f * barAlpha),
                Color.Transparent,
              ),
              startX = glintCenter - glintWidth / 2f,
              endX = glintCenter + glintWidth / 2f,
            ),
            topLeft = Offset.Zero,
            size = Size(barWidth, size.height),
          )
        }
      }
    }
  }
}

@Composable
private fun BackButton(enabled: Boolean, iconSize: Dp, onClick: () -> Unit) {
  BouncyIconButton(
    onClick = onClick,
    enabled = enabled,
    modifier = Modifier.testTag("nav_back_button"),
  ) {
    Icon(
      imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
      contentDescription = stringResource(R.string.action_back),
      tint = if (enabled) {
        MaterialTheme.colorScheme.onSurface
      } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.36f)
      },
      modifier = Modifier.size(iconSize),
    )
  }
}

@Composable
private fun ForwardButton(enabled: Boolean, iconSize: Dp, onClick: () -> Unit) {
  BouncyIconButton(
    onClick = onClick,
    enabled = enabled,
    modifier = Modifier.testTag("nav_forward_button"),
  ) {
    Icon(
      imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
      contentDescription = stringResource(R.string.action_forward),
      tint = if (enabled) {
        MaterialTheme.colorScheme.onSurface
      } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.36f)
      },
      modifier = Modifier.size(iconSize),
    )
  }
}

@Composable
private fun ReloadStopButton(
  isLoading: Boolean,
  iconSize: Dp,
  reduceMotion: Boolean,
  onClick: () -> Unit,
) {
  BouncyIconButton(
    onClick = onClick,
    modifier = Modifier.testTag("nav_reload_stop_button"),
  ) {
    AnimatedContent(
      targetState = isLoading,
      transitionSpec = {
        (fadeIn(PandaFoxMotion.microTween(reduceMotion, durationMs = 130)) +
          scaleIn(
            initialScale = 0.72f,
            animationSpec = PandaFoxMotion.bouncyFloatSpring(reduceMotion),
          )).togetherWith(
          fadeOut(PandaFoxMotion.microTween(reduceMotion, durationMs = 90)) +
            scaleOut(
              targetScale = 0.72f,
              animationSpec = PandaFoxMotion.microTween(reduceMotion, durationMs = 90),
            ),
        )
      },
      label = "reload_stop_swap",
    ) { loading ->
      Icon(
        imageVector = if (loading) Icons.Rounded.Close else Icons.Rounded.Refresh,
        contentDescription = stringResource(if (loading) R.string.action_stop else R.string.action_reload),
        tint = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.size(iconSize),
      )
    }
  }
}

@Composable
private fun HomeButton(iconSize: Dp, onClick: () -> Unit) {
  BouncyIconButton(
    onClick = onClick,
    modifier = Modifier.testTag("nav_home_button"),
  ) {
    Icon(
      imageVector = Icons.Outlined.Home,
      contentDescription = stringResource(R.string.action_home),
      tint = MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.size(iconSize),
    )
  }
}

@Composable
private fun MenuButton(iconSize: Dp, onClick: () -> Unit) {
  BouncyIconButton(
    onClick = onClick,
    modifier = Modifier.testTag("nav_menu_button"),
  ) {
    Icon(
      imageVector = Icons.Rounded.MoreVert,
      contentDescription = stringResource(R.string.action_menu),
      tint = MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.size(iconSize),
    )
  }
}

@Composable
private fun TabCounterButton(
  tabCount: Int,
  reduceMotion: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val label = if (tabCount > 99) ":D" else tabCount.toString()
  val description = stringResource(R.string.action_tabs, tabCount)
  val interactionSource = remember { MutableInteractionSource() }

  Box(
    modifier = modifier
      .size(48.dp)
      .bouncyPress(interactionSource = interactionSource, pressedScale = 0.86f)
      .clip(RoundedCornerShape(24.dp))
      .clickable(
        interactionSource = interactionSource,
        indication = androidx.compose.material3.ripple(bounded = false, radius = 20.dp),
        role = Role.Button,
        onClick = onClick,
      )
      .semantics { contentDescription = description },
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier = Modifier
        .size(18.dp)
        .border(
          width = 1.6.dp,
          color = MaterialTheme.colorScheme.onSurface,
          shape = RoundedCornerShape(5.dp),
        ),
      contentAlignment = Alignment.Center,
    ) {
      AnimatedContent(
        targetState = label,
        transitionSpec = {
          (fadeIn(PandaFoxMotion.microTween(reduceMotion, durationMs = 120)) +
            slideInVertically(
              initialOffsetY = { it / 2 },
              animationSpec = PandaFoxMotion.settleOffsetSpring(reduceMotion),
            )).togetherWith(
            fadeOut(PandaFoxMotion.microTween(reduceMotion, durationMs = 90)) +
              slideOutVertically(
                targetOffsetY = { -it / 2 },
                animationSpec = PandaFoxMotion.microTween(reduceMotion, durationMs = 90),
              ),
          )
        },
        label = "tab_counter_label",
      ) { countText ->
        Text(
          text = countText,
          color = MaterialTheme.colorScheme.onSurface,
          fontSize = if (tabCount >= 10) 9.sp else 10.sp,
          fontWeight = FontWeight.Bold,
          lineHeight = 11.sp,
        )
      }
    }
  }
}
