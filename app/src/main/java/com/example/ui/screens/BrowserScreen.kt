package com.example.ui.screens

import android.os.Build
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.ActivePanel
import com.example.ui.components.BrowserMenuOverlay
import com.example.ui.components.BrowserPanelOverlay
import com.example.ui.components.BrowserToolbar
import com.example.ui.components.TabSwitcherOverlay
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.PandaFoxMotion
import com.example.viewmodel.BrowserViewModel
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoView

@Composable
fun BrowserScreen(
  viewModel: BrowserViewModel,
  modifier: Modifier = Modifier,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val geckoSession by viewModel.geckoSession.collectAsStateWithLifecycle()
  val focusManager = LocalFocusManager.current
  var isAddressFocused by remember { mutableStateOf(false) }

  LaunchedEffect(Unit) {
    withFrameNanos { }
    viewModel.ensureEngineReady()
  }

  val hasOverlay = uiState.isMenuOpen || uiState.activePanel != ActivePanel.NONE
  BackHandler(enabled = isAddressFocused || hasOverlay || uiState.canGoBack) {
    if (isAddressFocused) {
      focusManager.clearFocus()
    } else {
      focusManager.clearFocus()
      viewModel.goBack()
    }
  }

  val reduceMotion = LocalReduceMotion.current
  val toolbarBlurRadius by animateDpAsState(
    targetValue = if (hasOverlay && !reduceMotion && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 6.dp else 0.dp,
    animationSpec = PandaFoxMotion.microTween(reduceMotion, durationMs = 170),
    label = "toolbar_blur",
  )

  Box(modifier = modifier.fillMaxSize()) {
    Scaffold(
      modifier = Modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background),
      containerColor = MaterialTheme.colorScheme.background,
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      topBar = {
        BrowserToolbar(
          currentUrl = uiState.currentUrl,
          displayHost = uiState.displayHost,
          isSecure = uiState.isSecure,
          isLoading = uiState.isLoading,
          progress = uiState.progress,
          canGoBack = uiState.canGoBack,
          canGoForward = uiState.canGoForward,
          isBookmarked = uiState.isBookmarked,
          showHomeButton = uiState.settings.showHomeButton,
          showBookmarkButton = uiState.settings.showBookmarkButton,
          tabCount = uiState.tabCount,
          onBack = {
            focusManager.clearFocus()
            viewModel.goBack()
          },
          onForward = {
            focusManager.clearFocus()
            viewModel.goForward()
          },
          onReloadOrStop = {
            focusManager.clearFocus()
            viewModel.reloadOrStop()
          },
          onHome = {
            focusManager.clearFocus()
            viewModel.goHome()
          },
          onToggleBookmark = {
            focusManager.clearFocus()
            viewModel.toggleBookmarkCurrentPage()
          },
          onTabsClick = {
            focusManager.clearFocus()
            viewModel.toggleTabSwitcher()
          },
          onMenuClick = {
            focusManager.clearFocus()
            viewModel.toggleMenu()
          },
          onSubmitAddress = { input ->
            focusManager.clearFocus()
            viewModel.submitOmnibox(input)
          },
          onAddressFocusChanged = { isAddressFocused = it },
          modifier = if (toolbarBlurRadius > 0.dp) Modifier.blur(toolbarBlurRadius) else Modifier,
        )
      },
    ) { innerPadding ->
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding)
          .navigationBarsPadding()
          .imePadding(),
      ) {
        val activeSession = geckoSession
        when {
          activeSession != null -> {
            GeckoViewContainer(
              session = activeSession,
              modifier = Modifier
                .fillMaxSize()
                .testTag("geckoview_surface"),
            )
          }
          uiState.engineInitError != null -> {
            EngineErrorView(
              message = uiState.engineInitError.orEmpty(),
              onRetry = viewModel::retryCurrentPage,
              modifier = Modifier.fillMaxSize(),
            )
          }
          else -> {
            Box(
              modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
              contentAlignment = Alignment.Center,
            ) {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(
                  color = MaterialTheme.colorScheme.primary,
                  strokeWidth = 2.dp,
                  modifier = Modifier.size(24.dp),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                  text = stringResource(R.string.engine_starting),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }

        AnimatedVisibility(
          visible = uiState.noticeMessage != null,
          enter = fadeIn(PandaFoxMotion.microTween(reduceMotion)) +
            slideInVertically(
              initialOffsetY = { -it / 2 },
              animationSpec = PandaFoxMotion.settleOffsetSpring(reduceMotion),
            ) +
            scaleIn(
              initialScale = 0.94f,
              animationSpec = PandaFoxMotion.bouncyFloatSpring(reduceMotion),
            ),
          exit = fadeOut(PandaFoxMotion.microTween(reduceMotion, durationMs = 120)) +
            slideOutVertically(
              targetOffsetY = { -it / 2 },
              animationSpec = PandaFoxMotion.microTween(reduceMotion, durationMs = 120),
            ) +
            scaleOut(
              targetScale = 0.95f,
              animationSpec = PandaFoxMotion.microTween(reduceMotion, durationMs = 120),
            ),
          modifier = Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
          NoticeBanner(
            message = uiState.noticeMessage.orEmpty(),
            isError = uiState.isErrorNotice,
            onRetry = if (uiState.isErrorNotice && uiState.currentUrl.isNotBlank()) {
              viewModel::retryCurrentPage
            } else {
              null
            },
            onDismiss = viewModel::dismissNotice,
          )
        }
      }
    }

    // Frosted-glass three-dot overflow menu
    BrowserMenuOverlay(
      visible = uiState.isMenuOpen,
      showHistory = uiState.settings.showHistoryInMenu,
      showBookmarks = uiState.settings.showBookmarksInMenu,
      showDownloads = uiState.settings.showDownloadsInMenu,
      onDismiss = viewModel::closeMenu,
      onNewTab = viewModel::openNewTab,
      onHistory = { viewModel.openPanel(ActivePanel.HISTORY) },
      onBookmarks = { viewModel.openPanel(ActivePanel.BOOKMARKS) },
      onDownloads = { viewModel.openPanel(ActivePanel.DOWNLOADS) },
      onSettings = { viewModel.openPanel(ActivePanel.SETTINGS) },
    )

    // Minimal tab switcher overlay
    TabSwitcherOverlay(
      visible = uiState.activePanel == ActivePanel.TABS,
      tabs = uiState.tabs,
      activeTabId = uiState.activeTabId,
      onDismiss = viewModel::closeOverlays,
      onNewTab = viewModel::openNewTab,
      onSelectTab = viewModel::selectTab,
      onCloseTab = viewModel::closeTab,
    )

    // Bookmarks, History, and Downloads panels
    BrowserPanelOverlay(
      activePanel = uiState.activePanel,
      bookmarks = uiState.bookmarks,
      history = uiState.history,
      downloads = uiState.downloads,
      onDismiss = viewModel::closeOverlays,
      onOpenUrl = viewModel::navigateToUrl,
      onDeleteBookmark = viewModel::deleteBookmark,
      onDeleteHistoryItem = viewModel::deleteHistoryItem,
      onClearHistory = viewModel::clearHistory,
      onRemoveDownload = viewModel::removeDownload,
      onClearDownloads = viewModel::clearDownloads,
    )

    // Dedicated minimal native Android Settings screen
    AnimatedVisibility(
      visible = uiState.activePanel == ActivePanel.SETTINGS,
      enter = slideInHorizontally(
        initialOffsetX = { it / 4 },
        animationSpec = PandaFoxMotion.settleOffsetSpring(reduceMotion),
      ) + fadeIn(PandaFoxMotion.navTween(reduceMotion, durationMs = 200)),
      exit = slideOutHorizontally(
        targetOffsetX = { it / 4 },
        animationSpec = PandaFoxMotion.navTween(reduceMotion, durationMs = 200),
      ) + fadeOut(PandaFoxMotion.microTween(reduceMotion, durationMs = 150)),
    ) {
      SettingsScreen(
        settings = uiState.settings,
        bookmarkCount = uiState.bookmarks.size,
        onNavigateBack = viewModel::closeOverlays,
        onSelectAppearanceMode = viewModel::setAppearanceMode,
        onSetShowBookmarkButton = viewModel::setShowBookmarkButton,
        onSetShowHomeButton = viewModel::setShowHomeButton,
        onSetShowBookmarksInMenu = viewModel::setShowBookmarksInMenu,
        onSetShowHistoryInMenu = viewModel::setShowHistoryInMenu,
        onSetShowDownloadsInMenu = viewModel::setShowDownloadsInMenu,
        onManageBookmarks = { viewModel.openPanel(ActivePanel.BOOKMARKS) },
        onSelectSearchEngine = viewModel::setSearchEngine,
      )
    }
  }
}

@Composable
private fun GeckoViewContainer(
  session: GeckoSession,
  modifier: Modifier = Modifier,
) {
  val bgArgb = MaterialTheme.colorScheme.background.let { c ->
    android.graphics.Color.argb(
      (c.alpha * 255f).toInt(),
      (c.red * 255f).toInt(),
      (c.green * 255f).toInt(),
      (c.blue * 255f).toInt(),
    )
  }
  AndroidView(
    modifier = modifier,
    factory = { context ->
      GeckoView(context).apply {
        layoutParams = ViewGroup.LayoutParams(
          ViewGroup.LayoutParams.MATCH_PARENT,
          ViewGroup.LayoutParams.MATCH_PARENT,
        )
        setViewBackend(GeckoView.BACKEND_SURFACE_VIEW)
        coverUntilFirstPaint(bgArgb)
        setSession(session)
      }
    },
    update = { view ->
      if (view.session !== session) {
        view.setSession(session)
      }
    },
    onRelease = { view ->
      view.releaseSession()
    },
  )
}

@Composable
private fun EngineErrorView(
  message: String,
  onRetry: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .background(MaterialTheme.colorScheme.background)
      .padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier.widthIn(max = 360.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.WarningAmber,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.error,
        modifier = Modifier.size(32.dp),
      )
      Spacer(modifier = Modifier.height(10.dp))
      Text(
        text = stringResource(R.string.error_engine_title),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(16.dp))
      Button(onClick = onRetry) {
        Text(stringResource(R.string.action_retry))
      }
    }
  }
}

@Composable
private fun NoticeBanner(
  message: String,
  isError: Boolean,
  onRetry: (() -> Unit)?,
  onDismiss: () -> Unit,
) {
  val containerColor = if (isError) {
    MaterialTheme.colorScheme.errorContainer
  } else {
    MaterialTheme.colorScheme.surfaceVariant
  }
  val contentColor = if (isError) {
    MaterialTheme.colorScheme.onErrorContainer
  } else {
    MaterialTheme.colorScheme.onSurface
  }

  Surface(
    shape = RoundedCornerShape(12.dp),
    color = containerColor,
    tonalElevation = 2.dp,
    shadowElevation = 4.dp,
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      if (isError) {
        Icon(
          imageVector = Icons.Rounded.WarningAmber,
          contentDescription = null,
          tint = contentColor,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
      }
      Text(
        text = message,
        style = MaterialTheme.typography.labelMedium,
        color = contentColor,
        modifier = Modifier.weight(1f),
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
      if (onRetry != null) {
        TextButton(onClick = onRetry, modifier = Modifier.testTag("error_retry_button")) {
          Text(stringResource(R.string.action_retry), color = contentColor)
        }
      }
      TextButton(onClick = onDismiss, modifier = Modifier.testTag("error_dismiss_button")) {
        Text(stringResource(R.string.action_dismiss), color = contentColor)
      }
    }
  }
}
