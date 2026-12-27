package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.BouncyIconButton
import com.example.ui.theme.LocalPandaFoxColors
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.PandaFoxMotion

private enum class IndicatorState { SEARCH, SECURE, INSECURE }

/**
 * Rounded Arctic Fox address/search field with smooth focus/unfocus transitions,
 * animated security indicator swaps, playful bookmark feedback, and adaptive sizing.
 */
@Composable
fun AddressBar(
  currentUrl: String,
  displayHost: String,
  isSecure: Boolean,
  isBookmarked: Boolean,
  showBookmarkButton: Boolean,
  allowInlineBookmarkWhenUnfocused: Boolean,
  isFocused: Boolean,
  onFocusChanged: (Boolean) -> Unit,
  onToggleBookmark: () -> Unit,
  onSubmit: (String) -> Unit,
  modifier: Modifier = Modifier,
  focusRequester: FocusRequester = remember { FocusRequester() },
) {
  val focusManager = LocalFocusManager.current
  val extendedColors = LocalPandaFoxColors.current
  val reduceMotion = LocalReduceMotion.current
  val pillInteraction = remember { MutableInteractionSource() }

  var fieldValue by remember { mutableStateOf(TextFieldValue("")) }

  LaunchedEffect(currentUrl, displayHost, isFocused) {
    if (!isFocused) {
      val text = displayHost.ifBlank { currentUrl }
      fieldValue = TextFieldValue(text = text, selection = TextRange(text.length))
    }
  }

  val shape = RoundedCornerShape(22.dp)
  val pillBackground by animateColorAsState(
    targetValue = if (isFocused) {
      MaterialTheme.colorScheme.surfaceVariant
    } else {
      MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (extendedColors.isDark) 0.90f else 0.96f)
    },
    animationSpec = PandaFoxMotion.microTween(reduceMotion),
    label = "address_bg",
  )
  val borderColor by animateColorAsState(
    targetValue = if (isFocused) {
      MaterialTheme.colorScheme.primary.copy(alpha = 0.78f)
    } else {
      MaterialTheme.colorScheme.outline.copy(alpha = if (extendedColors.isDark) 0.55f else 0.45f)
    },
    animationSpec = PandaFoxMotion.microTween(reduceMotion),
    label = "address_border_color",
  )
  val borderWidth by animateDpAsState(
    targetValue = if (isFocused) 1.35.dp else 1.dp,
    animationSpec = PandaFoxMotion.microTween(reduceMotion),
    label = "address_border_width",
  )
  val fieldHeight by animateDpAsState(
    targetValue = if (isFocused) 42.dp else 38.dp,
    animationSpec = PandaFoxMotion.microTween(reduceMotion),
    label = "address_height",
  )

  val showTrailingBookmark = showBookmarkButton &&
    currentUrl.isNotBlank() &&
    (isFocused || allowInlineBookmarkWhenUnfocused)
  val showTrailingClear = isFocused && fieldValue.text.isNotEmpty()

  val indicatorState = when {
    isFocused || currentUrl.isBlank() -> IndicatorState.SEARCH
    isSecure -> IndicatorState.SECURE
    else -> IndicatorState.INSECURE
  }

  BoxWithConstraints(modifier = modifier) {
    val isUltraNarrow = !isFocused && maxWidth < 68.dp
    val isTight = !isFocused && maxWidth < 130.dp
    val startPadding = when {
      isUltraNarrow -> 4.dp
      isTight -> 8.dp
      else -> 12.dp
    }
    val endPadding = if (showTrailingBookmark || showTrailingClear) {
      0.dp
    } else if (isUltraNarrow) {
      4.dp
    } else if (isTight) {
      8.dp
    } else {
      12.dp
    }
    val indicatorSize = if (isTight) 14.dp else 16.dp
    val indicatorGap = when {
      isUltraNarrow -> 0.dp
      isTight -> 4.dp
      else -> 7.dp
    }
    val fontSize = if (isTight) 13.sp else 14.5.sp

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .height(fieldHeight)
        .clip(shape)
        .background(pillBackground)
        .border(width = borderWidth, color = borderColor, shape = shape)
        .clickable(
          enabled = !isFocused,
          interactionSource = pillInteraction,
          indication = null,
          onClick = { focusRequester.requestFocus() },
        )
        .padding(start = startPadding, end = endPadding),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (!isUltraNarrow) {
        AnimatedContent(
          targetState = indicatorState,
          transitionSpec = {
            (fadeIn(PandaFoxMotion.microTween(reduceMotion)) +
              scaleIn(
                initialScale = 0.78f,
                animationSpec = PandaFoxMotion.bouncyFloatSpring(reduceMotion),
              )).togetherWith(
              fadeOut(PandaFoxMotion.microTween(reduceMotion, durationMs = 110)) +
                scaleOut(
                  targetScale = 0.78f,
                  animationSpec = PandaFoxMotion.microTween(reduceMotion, durationMs = 110),
                ),
            )
          },
          label = "address_indicator",
        ) { state ->
          when (state) {
            IndicatorState.SEARCH -> {
              Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = stringResource(R.string.cd_connection_search),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(if (isTight) 15.dp else 17.dp),
              )
            }
            IndicatorState.SECURE -> {
              Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = stringResource(R.string.cd_connection_secure),
                tint = extendedColors.secureIndicator,
                modifier = Modifier.size(indicatorSize),
              )
            }
            IndicatorState.INSECURE -> {
              Icon(
                imageVector = Icons.Rounded.Public,
                contentDescription = stringResource(R.string.cd_connection_insecure),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(indicatorSize),
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.width(indicatorGap))

      Box(
        modifier = Modifier.weight(1f),
        contentAlignment = Alignment.CenterStart,
      ) {
        if (fieldValue.text.isEmpty()) {
          Text(
            text = stringResource(R.string.address_bar_placeholder),
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = fontSize),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        BasicTextField(
          value = fieldValue,
          onValueChange = { fieldValue = it },
          singleLine = true,
          textStyle = MaterialTheme.typography.bodyLarge.copy(
            fontSize = fontSize,
            color = MaterialTheme.colorScheme.onSurface,
          ),
          cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
          keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Uri,
            imeAction = ImeAction.Go,
            autoCorrectEnabled = false,
          ),
          keyboardActions = KeyboardActions(
            onGo = {
              val submitted = fieldValue.text
              focusManager.clearFocus()
              onSubmit(submitted)
            },
          ),
          modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focusRequester)
            .testTag("address_bar_input")
            .onFocusChanged { focusState ->
              val gainedFocus = focusState.isFocused && !isFocused
              onFocusChanged(focusState.isFocused)
              if (gainedFocus) {
                fieldValue = TextFieldValue(
                  text = currentUrl,
                  selection = TextRange(0, currentUrl.length),
                )
              }
            },
        )
      }

      AnimatedVisibility(
        visible = showTrailingClear,
        enter = fadeIn(PandaFoxMotion.microTween(reduceMotion)) + scaleIn(
          initialScale = 0.72f,
          animationSpec = PandaFoxMotion.bouncyFloatSpring(reduceMotion),
        ),
        exit = fadeOut(PandaFoxMotion.microTween(reduceMotion, durationMs = 100)) + scaleOut(
          targetScale = 0.72f,
          animationSpec = PandaFoxMotion.microTween(reduceMotion, durationMs = 100),
        ),
      ) {
        BouncyIconButton(
          onClick = { fieldValue = TextFieldValue("") },
          modifier = Modifier.testTag("address_clear_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = stringResource(R.string.action_clear_address),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }
      }

      AnimatedVisibility(
        visible = showTrailingBookmark,
        enter = fadeIn(PandaFoxMotion.microTween(reduceMotion)) + scaleIn(
          initialScale = 0.72f,
          animationSpec = PandaFoxMotion.bouncyFloatSpring(reduceMotion),
        ),
        exit = fadeOut(PandaFoxMotion.microTween(reduceMotion, durationMs = 100)) + scaleOut(
          targetScale = 0.72f,
          animationSpec = PandaFoxMotion.microTween(reduceMotion, durationMs = 100),
        ),
      ) {
        BouncyIconButton(
          onClick = onToggleBookmark,
          pressedScale = 0.80f,
          modifier = Modifier.testTag("nav_bookmark_button"),
        ) {
          AnimatedContent(
            targetState = isBookmarked,
            transitionSpec = {
              (fadeIn(PandaFoxMotion.microTween(reduceMotion, durationMs = 120)) +
                scaleIn(
                  initialScale = 0.68f,
                  animationSpec = PandaFoxMotion.pressSpring(reduceMotion),
                )).togetherWith(
                fadeOut(PandaFoxMotion.microTween(reduceMotion, durationMs = 90)) +
                  scaleOut(
                    targetScale = 0.72f,
                    animationSpec = PandaFoxMotion.microTween(reduceMotion, durationMs = 90),
                  ),
              )
            },
            label = "bookmark_star_toggle",
          ) { bookmarked ->
            Icon(
              imageVector = if (bookmarked) Icons.Rounded.Star else Icons.Outlined.StarBorder,
              contentDescription = stringResource(
                if (bookmarked) R.string.action_bookmark_remove else R.string.action_bookmark_add,
              ),
              tint = if (bookmarked) {
                MaterialTheme.colorScheme.primary
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant
              },
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }
  }
}
