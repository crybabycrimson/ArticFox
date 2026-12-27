package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.TabSummary
import com.example.ui.theme.BouncyIconButton
import com.example.ui.theme.LocalPandaFoxColors
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.PandaFoxMotion
import com.example.ui.theme.bouncyPress

@Composable
fun TabSwitcherOverlay(
  visible: Boolean,
  tabs: List<TabSummary>,
  activeTabId: String,
  onDismiss: () -> Unit,
  onNewTab: () -> Unit,
  onSelectTab: (String) -> Unit,
  onCloseTab: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val reduceMotion = LocalReduceMotion.current

  Box(modifier = modifier.fillMaxSize()) {
    AnimatedVisibility(
      visible = visible,
      enter = fadeIn(PandaFoxMotion.microTween(reduceMotion)),
      exit = fadeOut(PandaFoxMotion.microTween(reduceMotion)),
    ) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(Color.Black.copy(alpha = 0.36f))
          .clickable(
            indication = null,
            interactionSource = remember { MutableInteractionSource() },
            onClick = onDismiss,
          ),
      )
    }

    AnimatedVisibility(
      visible = visible,
      enter = slideInVertically(
        initialOffsetY = { it },
        animationSpec = PandaFoxMotion.settleOffsetSpring(reduceMotion),
      ) + fadeIn(PandaFoxMotion.navTween(reduceMotion, durationMs = 180)),
      exit = slideOutVertically(
        targetOffsetY = { it },
        animationSpec = PandaFoxMotion.navTween(reduceMotion, durationMs = 200),
      ) + fadeOut(PandaFoxMotion.microTween(reduceMotion)),
      modifier = Modifier.align(Alignment.BottomCenter),
    ) {
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("tab_switcher_sheet"),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shadowElevation = 12.dp,
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(top = 12.dp, bottom = 12.dp),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(start = 20.dp, end = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = stringResource(R.string.tabs_header, tabs.size),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
              val newTabInteraction = remember { MutableInteractionSource() }
              FilledTonalIconButton(
                onClick = onNewTab,
                interactionSource = newTabInteraction,
                modifier = Modifier
                  .bouncyPress(newTabInteraction, pressedScale = 0.88f)
                  .testTag("tabs_new_tab_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Add,
                  contentDescription = stringResource(R.string.action_new_tab),
                  modifier = Modifier.size(20.dp),
                )
              }
              Spacer(modifier = Modifier.width(4.dp))
              BouncyIconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("tabs_dismiss_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Close,
                  contentDescription = stringResource(R.string.action_dismiss),
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }

          HorizontalDivider(
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
          )

          LazyColumn(
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(max = 360.dp)
              .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            items(items = tabs, key = { it.id }) { tab ->
              TabRowItem(
                tab = tab,
                isActive = tab.id == activeTabId,
                onSelect = { onSelectTab(tab.id) },
                onClose = { onCloseTab(tab.id) },
                modifier = Modifier.animateItem(
                  fadeInSpec = PandaFoxMotion.microTween(reduceMotion, durationMs = 180),
                  placementSpec = PandaFoxMotion.itemPlacementSpring(reduceMotion),
                  fadeOutSpec = PandaFoxMotion.microTween(reduceMotion, durationMs = 140),
                ),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun TabRowItem(
  tab: TabSummary,
  isActive: Boolean,
  onSelect: () -> Unit,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val extendedColors = LocalPandaFoxColors.current
  val reduceMotion = LocalReduceMotion.current
  val interactionSource = remember { MutableInteractionSource() }
  val shape = RoundedCornerShape(12.dp)

  val borderColor by animateColorAsState(
    targetValue = if (isActive) {
      MaterialTheme.colorScheme.primary
    } else {
      MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
    },
    animationSpec = PandaFoxMotion.microTween(reduceMotion),
    label = "tab_border_color",
  )
  val borderWidth by animateDpAsState(
    targetValue = if (isActive) 1.5.dp else 1.dp,
    animationSpec = PandaFoxMotion.microTween(reduceMotion),
    label = "tab_border_width",
  )
  val rowBackground by animateColorAsState(
    targetValue = if (isActive) {
      MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
    } else {
      MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    },
    animationSpec = PandaFoxMotion.microTween(reduceMotion),
    label = "tab_row_bg",
  )

  Row(
    modifier = modifier
      .fillMaxWidth()
      .height(58.dp)
      .bouncyPress(interactionSource = interactionSource, pressedScale = 0.975f)
      .clip(shape)
      .background(rowBackground)
      .border(width = borderWidth, color = borderColor, shape = shape)
      .clickable(
        interactionSource = interactionSource,
        indication = ripple(),
        onClick = onSelect,
      )
      .padding(start = 14.dp, end = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      imageVector = if (tab.isSecure) Icons.Rounded.Lock else Icons.Outlined.Public,
      contentDescription = null,
      tint = if (tab.isSecure) extendedColors.secureIndicator else MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.size(18.dp),
    )

    Spacer(modifier = Modifier.width(12.dp))

    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = tab.title.ifBlank { stringResource(R.string.tab_new_title) },
        style = MaterialTheme.typography.bodyMedium.copy(
          fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
        ),
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (tab.displayHost.isNotBlank()) {
        Text(
          text = tab.displayHost,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    BouncyIconButton(
      onClick = onClose,
      modifier = Modifier.testTag("close_tab_${tab.id}"),
    ) {
      Icon(
        imageVector = Icons.Rounded.Close,
        contentDescription = stringResource(R.string.action_close_tab),
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(18.dp),
      )
    }
  }
}
