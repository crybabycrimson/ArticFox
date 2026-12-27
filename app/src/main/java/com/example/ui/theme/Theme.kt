package com.example.ui.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.model.AppearanceMode

private val ArcticDarkColorScheme = darkColorScheme(
  primary = ArcticDarkAccent,
  onPrimary = ArcticDarkOnAccent,
  primaryContainer = ArcticDarkAccentContainer,
  onPrimaryContainer = ArcticDarkOnAccentContainer,
  secondary = ArcticDarkSecondaryText,
  background = ArcticDarkBackground,
  onBackground = ArcticDarkPrimaryText,
  surface = ArcticDarkToolbar,
  onSurface = ArcticDarkPrimaryText,
  surfaceVariant = ArcticDarkAddressBar,
  onSurfaceVariant = ArcticDarkSecondaryText,
  outline = ArcticDarkBorder,
  outlineVariant = ArcticDarkBorder,
  error = ArcticDarkError,
  errorContainer = ArcticDarkErrorContainer,
  onErrorContainer = ArcticDarkOnErrorContainer,
)

private val ArcticLightColorScheme = lightColorScheme(
  primary = ArcticLightAccent,
  onPrimary = ArcticLightOnAccent,
  primaryContainer = ArcticLightAccentContainer,
  onPrimaryContainer = ArcticLightOnAccentContainer,
  secondary = ArcticLightSecondaryText,
  background = ArcticLightBackground,
  onBackground = ArcticLightPrimaryText,
  surface = ArcticLightToolbar,
  onSurface = ArcticLightPrimaryText,
  surfaceVariant = ArcticLightAddressBar,
  onSurfaceVariant = ArcticLightSecondaryText,
  outline = ArcticLightBorder,
  outlineVariant = ArcticLightBorder,
  error = ArcticLightError,
  errorContainer = ArcticLightErrorContainer,
  onErrorContainer = ArcticLightOnErrorContainer,
)

data class PandaFoxExtendedColors(
  val secureIndicator: Color,
  val frostedMenuSurface: Color,
  val isDark: Boolean,
)

val LocalPandaFoxColors = staticCompositionLocalOf {
  PandaFoxExtendedColors(
    secureIndicator = ArcticLightSecure,
    frostedMenuSurface = ArcticLightFrostedMenu,
    isDark = false,
  )
}

@Composable
fun PandaFoxTheme(
  appearanceMode: AppearanceMode = AppearanceMode.SYSTEM,
  content: @Composable () -> Unit,
) {
  ProvideReduceMotion {
    val reduceMotion = LocalReduceMotion.current
    val systemDark = isSystemInDarkTheme()
    val isDark = when (appearanceMode) {
      AppearanceMode.SYSTEM -> systemDark
      AppearanceMode.LIGHT -> false
      AppearanceMode.DARK -> true
    }

    val targetScheme = if (isDark) ArcticDarkColorScheme else ArcticLightColorScheme
    val animatedColorScheme = animateColorScheme(targetScheme, reduceMotion)

    val spec = PandaFoxMotion.themeColorTween(reduceMotion)
    val animatedSecure = animateColorAsState(
      targetValue = if (isDark) ArcticDarkSecure else ArcticLightSecure,
      animationSpec = spec,
      label = "arctic_secure",
    ).value
    val animatedFrosted = animateColorAsState(
      targetValue = if (isDark) ArcticDarkFrostedMenu else ArcticLightFrostedMenu,
      animationSpec = spec,
      label = "arctic_frosted",
    ).value

    val view = LocalView.current
    if (!view.isInEditMode) {
      SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !isDark
        controller.isAppearanceLightNavigationBars = !isDark
      }
    }

    val extendedColors = PandaFoxExtendedColors(
      secureIndicator = animatedSecure,
      frostedMenuSurface = animatedFrosted,
      isDark = isDark,
    )

    CompositionLocalProvider(LocalPandaFoxColors provides extendedColors) {
      MaterialTheme(
        colorScheme = animatedColorScheme,
        typography = PandaFoxTypography,
        content = content,
      )
    }
  }
}

@Composable
private fun animateColorScheme(target: ColorScheme, reduceMotion: Boolean): ColorScheme {
  val spec = PandaFoxMotion.themeColorTween(reduceMotion)
  return target.copy(
    primary = animateColorAsState(target.primary, spec, label = "c_primary").value,
    onPrimary = animateColorAsState(target.onPrimary, spec, label = "c_onPrimary").value,
    primaryContainer = animateColorAsState(target.primaryContainer, spec, label = "c_primaryContainer").value,
    onPrimaryContainer = animateColorAsState(target.onPrimaryContainer, spec, label = "c_onPrimaryContainer").value,
    secondary = animateColorAsState(target.secondary, spec, label = "c_secondary").value,
    background = animateColorAsState(target.background, spec, label = "c_background").value,
    onBackground = animateColorAsState(target.onBackground, spec, label = "c_onBackground").value,
    surface = animateColorAsState(target.surface, spec, label = "c_surface").value,
    onSurface = animateColorAsState(target.onSurface, spec, label = "c_onSurface").value,
    surfaceVariant = animateColorAsState(target.surfaceVariant, spec, label = "c_surfaceVariant").value,
    onSurfaceVariant = animateColorAsState(target.onSurfaceVariant, spec, label = "c_onSurfaceVariant").value,
    outline = animateColorAsState(target.outline, spec, label = "c_outline").value,
    outlineVariant = animateColorAsState(target.outlineVariant, spec, label = "c_outlineVariant").value,
    error = animateColorAsState(target.error, spec, label = "c_error").value,
    errorContainer = animateColorAsState(target.errorContainer, spec, label = "c_errorContainer").value,
    onErrorContainer = animateColorAsState(target.onErrorContainer, spec, label = "c_onErrorContainer").value,
  )
}
