package com.example.ui.components

import android.text.format.Formatter
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ActivePanel
import com.example.model.BookmarkItem
import com.example.model.DownloadItem
import com.example.model.HistoryItem
import com.example.ui.theme.BouncyIconButton
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.PandaFoxMotion
import com.example.ui.theme.bouncyPress

@Composable
fun BrowserPanelOverlay(
  activePanel: ActivePanel,
  bookmarks: List<BookmarkItem>,
  history: List<HistoryItem>,
  downloads: List<DownloadItem>,
  onDismiss: () -> Unit,
  onOpenUrl: (String) -> Unit,
  onDeleteBookmark: (Long) -> Unit,
  onDeleteHistoryItem: (Long) -> Unit,
  onClearHistory: () -> Unit,
  onRemoveDownload: (Long) -> Unit,
  onClearDownloads: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val reduceMotion = LocalReduceMotion.current
  val isVisible = activePanel == ActivePanel.BOOKMARKS ||
    activePanel == ActivePanel.HISTORY ||
    activePanel == ActivePanel.DOWNLOADS

  // Preserve the last visible panel so exit animations never flash a wrong title/list.
  var displayedPanel by remember { mutableStateOf(ActivePanel.BOOKMARKS) }
  if (isVisible) {
    displayedPanel = activePanel
  }

  Box(modifier = modifier.fillMaxSize()) {
    AnimatedVisibility(
      visible = isVisible,
      enter = fadeIn(PandaFoxMotion.microTween(reduceMotion)),
      exit = fadeOut(PandaFoxMotion.microTween(reduceMotion)),
    ) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(Color(0xFF0E1822).copy(alpha = 0.42f))
          .clickable(
            indication = null,
            interactionSource = remember { MutableInteractionSource() },
            onClick = onDismiss,
          ),
      )
    }

    AnimatedVisibility(
      visible = isVisible,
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
          .testTag("browser_panel_${displayedPanel.name.lowercase()}"),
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
          val titleRes = when (displayedPanel) {
            ActivePanel.BOOKMARKS -> R.string.action_bookmarks
            ActivePanel.HISTORY -> R.string.action_history
            ActivePanel.DOWNLOADS -> R.string.action_downloads
            else -> R.string.action_bookmarks
          }

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(start = 20.dp, end = 8.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = stringResource(titleRes),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
              if (displayedPanel == ActivePanel.HISTORY && history.isNotEmpty()) {
                val clearInteraction = remember { MutableInteractionSource() }
                TextButton(
                  onClick = onClearHistory,
                  interactionSource = clearInteraction,
                  modifier = Modifier
                    .bouncyPress(clearInteraction, pressedScale = 0.94f)
                    .testTag("history_clear_all_button"),
                ) {
                  Text(stringResource(R.string.action_clear_all))
                }
              }
              if (displayedPanel == ActivePanel.DOWNLOADS && downloads.isNotEmpty()) {
                val clearInteraction = remember { MutableInteractionSource() }
                TextButton(
                  onClick = onClearDownloads,
                  interactionSource = clearInteraction,
                  modifier = Modifier
                    .bouncyPress(clearInteraction, pressedScale = 0.94f)
                    .testTag("downloads_clear_all_button"),
                ) {
                  Text(stringResource(R.string.action_clear_all))
                }
              }
              BouncyIconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("panel_dismiss_button"),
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

          when (displayedPanel) {
            ActivePanel.BOOKMARKS -> BookmarksContent(bookmarks, reduceMotion, onOpenUrl, onDeleteBookmark)
            ActivePanel.HISTORY -> HistoryContent(history, reduceMotion, onOpenUrl, onDeleteHistoryItem)
            ActivePanel.DOWNLOADS -> DownloadsContent(downloads, reduceMotion, onOpenUrl, onRemoveDownload)
            else -> Unit
          }
        }
      }
    }
  }
}

@Composable
private fun BookmarksContent(
  items: List<BookmarkItem>,
  reduceMotion: Boolean,
  onOpenUrl: (String) -> Unit,
  onDelete: (Long) -> Unit,
) {
  AnimatedContent(
    targetState = items.isEmpty(),
    transitionSpec = {
      (fadeIn(PandaFoxMotion.microTween(reduceMotion, durationMs = 170)) +
        scaleIn(initialScale = 0.96f, animationSpec = PandaFoxMotion.bouncyFloatSpring(reduceMotion)))
        .togetherWith(
          fadeOut(PandaFoxMotion.microTween(reduceMotion, durationMs = 120)) +
            scaleOut(targetScale = 0.96f, animationSpec = PandaFoxMotion.microTween(reduceMotion, durationMs = 120)),
        )
    },
    label = "bookmarks_empty_toggle",
  ) { isEmpty ->
    if (isEmpty) {
      EmptyPanelState(
        icon = Icons.Outlined.BookmarkBorder,
        message = stringResource(R.string.empty_bookmarks),
        hint = stringResource(R.string.empty_bookmarks_hint),
      )
    } else {
      LazyColumn(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(max = 380.dp),
      ) {
        items(items, key = { it.id }) { item ->
          PanelUrlRow(
            title = item.title,
            subtitle = item.url,
            onClick = { onOpenUrl(item.url) },
            onDelete = { onDelete(item.id) },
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

@Composable
private fun HistoryContent(
  items: List<HistoryItem>,
  reduceMotion: Boolean,
  onOpenUrl: (String) -> Unit,
  onDelete: (Long) -> Unit,
) {
  AnimatedContent(
    targetState = items.isEmpty(),
    transitionSpec = {
      (fadeIn(PandaFoxMotion.microTween(reduceMotion, durationMs = 170)) +
        scaleIn(initialScale = 0.96f, animationSpec = PandaFoxMotion.bouncyFloatSpring(reduceMotion)))
        .togetherWith(
          fadeOut(PandaFoxMotion.microTween(reduceMotion, durationMs = 120)) +
            scaleOut(targetScale = 0.96f, animationSpec = PandaFoxMotion.microTween(reduceMotion, durationMs = 120)),
        )
    },
    label = "history_empty_toggle",
  ) { isEmpty ->
    if (isEmpty) {
      EmptyPanelState(
        icon = Icons.Outlined.History,
        message = stringResource(R.string.empty_history),
      )
    } else {
      LazyColumn(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(max = 380.dp),
      ) {
        items(items, key = { it.id }) { item ->
          PanelUrlRow(
            title = item.title,
            subtitle = item.url,
            onClick = { onOpenUrl(item.url) },
            onDelete = { onDelete(item.id) },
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

@Composable
private fun DownloadsContent(
  items: List<DownloadItem>,
  reduceMotion: Boolean,
  onOpenUrl: (String) -> Unit,
  onDelete: (Long) -> Unit,
) {
  val context = LocalContext.current
  AnimatedContent(
    targetState = items.isEmpty(),
    transitionSpec = {
      (fadeIn(PandaFoxMotion.microTween(reduceMotion, durationMs = 170)) +
        scaleIn(initialScale = 0.96f, animationSpec = PandaFoxMotion.bouncyFloatSpring(reduceMotion)))
        .togetherWith(
          fadeOut(PandaFoxMotion.microTween(reduceMotion, durationMs = 120)) +
            scaleOut(targetScale = 0.96f, animationSpec = PandaFoxMotion.microTween(reduceMotion, durationMs = 120)),
        )
    },
    label = "downloads_empty_toggle",
  ) { isEmpty ->
    if (isEmpty) {
      EmptyPanelState(
        icon = Icons.Outlined.Download,
        message = stringResource(R.string.empty_downloads),
      )
    } else {
      LazyColumn(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(max = 380.dp),
      ) {
        items(items, key = { it.id }) { item ->
          val sizeLabel = if (item.sizeBytes > 0L) {
            " · ${Formatter.formatShortFileSize(context, item.sizeBytes)}"
          } else {
            ""
          }
          PanelUrlRow(
            title = item.fileName,
            subtitle = "${item.status}$sizeLabel",
            onClick = { onOpenUrl(item.url) },
            onDelete = { onDelete(item.id) },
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

@Composable
private fun PanelUrlRow(
  title: String,
  subtitle: String,
  onClick: () -> Unit,
  onDelete: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val interactionSource = remember { MutableInteractionSource() }
  Row(
    modifier = modifier
      .fillMaxWidth()
      .height(60.dp)
      .bouncyPress(interactionSource = interactionSource, pressedScale = 0.985f)
      .clickable(
        interactionSource = interactionSource,
        indication = ripple(),
        onClick = onClick,
      )
      .padding(start = 20.dp, end = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    BouncyIconButton(onClick = onDelete) {
      Icon(
        imageVector = Icons.Outlined.Delete,
        contentDescription = stringResource(R.string.action_delete),
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(18.dp),
      )
    }
  }
}

@Composable
private fun EmptyPanelState(
  icon: ImageVector,
  message: String,
  hint: String? = null,
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 24.dp, vertical = 40.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
      modifier = Modifier.size(32.dp),
    )
    Spacer(modifier = Modifier.height(10.dp))
    Text(
      text = message,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    if (!hint.isNullOrBlank()) {
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = hint,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
      )
    }
  }
}
