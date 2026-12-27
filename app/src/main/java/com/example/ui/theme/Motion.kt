package com.example.ui.theme

import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize

/**
 * Tracks whether the user disabled or reduced system animations via
 * Android's Animator Duration Scale (including "Remove animations").
 */
val LocalReduceMotion = compositionLocalOf { false }

/**
 * Observes `Settings.Global.ANIMATOR_DURATION_SCALE` reactively so PandaFox Alpha
 * immediately respects system accessibility animation preferences.
 */
@Composable
fun ProvideReduceMotion(content: @Composable () -> Unit) {
  val context = LocalContext.current
  val resolver = context.contentResolver

  fun readReduceMotion(): Boolean {
    val scale = runCatching {
      Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    }.getOrDefault(1f)
    return scale <= 0.01f
  }

  var reduceMotion by remember { mutableStateOf(readReduceMotion()) }

  DisposableEffect(resolver) {
    val uri = Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE)
    val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
      override fun onChange(selfChange: Boolean) {
        reduceMotion = readReduceMotion()
      }
    }
    runCatching {
      resolver.registerContentObserver(uri, false, observer)
    }
    onDispose {
      runCatching {
        resolver.unregisterContentObserver(observer)
      }
    }
  }

  CompositionLocalProvider(LocalReduceMotion provides reduceMotion, content = content)
}

/**
 * Centralized Arctic Fox motion language:
 * - Subtle spring physics for lively, slightly playful touch response without harsh overshoot.
 * - Calibrated durations: micro (150ms), navigation (240ms), theme crossfade (300ms).
 * - Automatically collapses to `snap()` when Reduce Motion is active.
 */
object PandaFoxMotion {
  const val MICRO_MS = 150
  const val NAV_MS = 240
  const val THEME_MS = 300

  val SmoothEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

  fun <T> microTween(reduceMotion: Boolean, durationMs: Int = MICRO_MS): FiniteAnimationSpec<T> =
    if (reduceMotion) snap() else tween(durationMillis = durationMs, easing = SmoothEasing)

  fun <T> navTween(reduceMotion: Boolean, durationMs: Int = NAV_MS): FiniteAnimationSpec<T> =
    if (reduceMotion) snap() else tween(durationMillis = durationMs, easing = SmoothEasing)

  fun themeColorTween(reduceMotion: Boolean): FiniteAnimationSpec<Color> =
    if (reduceMotion) snap() else tween(durationMillis = THEME_MS, easing = SmoothEasing)

  fun pressSpring(reduceMotion: Boolean): FiniteAnimationSpec<Float> =
    if (reduceMotion) snap() else spring(
      dampingRatio = 0.56f,
      stiffness = Spring.StiffnessMedium,
    )

  fun bouncyFloatSpring(reduceMotion: Boolean): FiniteAnimationSpec<Float> =
    if (reduceMotion) snap() else spring(
      dampingRatio = 0.72f,
      stiffness = Spring.StiffnessMedium,
    )

  fun settleOffsetSpring(reduceMotion: Boolean): FiniteAnimationSpec<IntOffset> =
    if (reduceMotion) snap() else spring(
      dampingRatio = 0.78f,
      stiffness = Spring.StiffnessMediumLow,
    )

  fun layoutSizeSpring(reduceMotion: Boolean): FiniteAnimationSpec<IntSize> =
    if (reduceMotion) snap() else spring(
      dampingRatio = 0.80f,
      stiffness = Spring.StiffnessMedium,
    )

  fun itemPlacementSpring(reduceMotion: Boolean): FiniteAnimationSpec<IntOffset> =
    if (reduceMotion) snap() else spring(
      dampingRatio = 0.76f,
      stiffness = Spring.StiffnessMedium,
    )
}

/**
 * Pure GPU-layer press-down & spring-back modifier. Does not alter layout or delay click dispatch.
 */
fun Modifier.bouncyPress(
  interactionSource: MutableInteractionSource,
  pressedScale: Float = 0.96f,
  enabled: Boolean = true,
): Modifier = composed {
  val reduceMotion = LocalReduceMotion.current
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (enabled && isPressed && !reduceMotion) pressedScale else 1f,
    animationSpec = PandaFoxMotion.pressSpring(reduceMotion),
    label = "bouncy_press_scale",
  )
  graphicsLayer {
    scaleX = scale
    scaleY = scale
  }
}

/**
 * Drop-in Material 3 `IconButton` (preserving full 48.dp touch targets) with a subtle
 * spring press-down and spring-back response.
 */
@Composable
fun BouncyIconButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  pressedScale: Float = 0.86f,
  colors: IconButtonColors = IconButtonDefaults.iconButtonColors(),
  content: @Composable () -> Unit,
) {
  val interactionSource = remember { MutableInteractionSource() }
  IconButton(
    onClick = onClick,
    modifier = modifier.bouncyPress(
      interactionSource = interactionSource,
      pressedScale = pressedScale,
      enabled = enabled,
    ),
    enabled = enabled,
    colors = colors,
    interactionSource = interactionSource,
    content = content,
  )
}
