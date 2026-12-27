package com.example.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.core.BrowserCore
import com.example.core.BrowserCoreProvider
import com.example.core.NavigationIntent
import com.example.data.BookmarkRepository
import com.example.data.BrowserDatabaseHelper
import com.example.data.DownloadRepository
import com.example.data.HistoryRepository
import com.example.data.SettingsManager
import com.example.engine.GeckoViewManager
import com.example.engine.TabManager
import com.example.model.ActivePanel
import com.example.model.AppearanceMode
import com.example.model.BrowserUiState
import com.example.model.SearchEngine
import com.example.model.TabSummary
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.mozilla.geckoview.GeckoSession
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

class BrowserViewModel(
  application: Application,
) : AndroidViewModel(application) {

  private val browserCore: BrowserCore = BrowserCoreProvider.instance
  private val dbHelper = BrowserDatabaseHelper(application)
  private val bookmarkRepository = BookmarkRepository(dbHelper)
  private val historyRepository = HistoryRepository(dbHelper)
  private val downloadRepository = DownloadRepository(application, dbHelper)
  private val settingsManager = SettingsManager(application)

  private val _uiState = MutableStateFlow(
    BrowserUiState(
      settings = settingsManager.settings.value,
    ),
  )
  val uiState: StateFlow<BrowserUiState> = _uiState.asStateFlow()

  private val _geckoSession = MutableStateFlow<GeckoSession?>(null)
  val geckoSession: StateFlow<GeckoSession?> = _geckoSession.asStateFlow()

  private var pendingUrl: String? = null
  private val autoRecoveredTabIds = mutableSetOf<String>()

  private val tabManager = TabManager(
    context = application,
    isJavaScriptEnabled = { settingsManager.settings.value.javaScriptEnabled },
    isSchemeAllowed = browserCore::isAllowedNavigationScheme,
    formatDisplayHost = browserCore::formatDisplayHost,
    onTabUpdated = { _, activeTab, allTabs ->
      syncFromActiveTab(activeTab, allTabs)
    },
    onPageVisited = { url, title ->
      viewModelScope.launch {
        historyRepository.recordVisit(url, title)
      }
    },
    onDownloadRequested = { uri, mimeType, contentLength ->
      startDownload(uri, mimeType, contentLength)
    },
    onBlockedScheme = {
      showNotice(
        message = getApplication<Application>().getString(R.string.error_unsupported_scheme),
        isError = true,
      )
    },
    onLoadError = { tabId, _ ->
      if (_uiState.value.activeTabId == tabId) {
        showNotice(
          message = getApplication<Application>().getString(R.string.error_load_failed),
          isError = true,
        )
      }
    },
    onContentProcessTerminated = { tabId, crashed ->
      handleContentProcessTerminated(tabId, crashed)
    },
  )

  init {
    // Load local SQLite persistence and keep UI state reactive.
    viewModelScope.launch {
      bookmarkRepository.load()
      historyRepository.load()
      downloadRepository.load()
    }
    viewModelScope.launch {
      bookmarkRepository.bookmarks.collect { list ->
        _uiState.update { state ->
          state.copy(
            bookmarks = list,
            isBookmarked = list.any { it.url == state.currentUrl },
          )
        }
      }
    }
    viewModelScope.launch {
      historyRepository.history.collect { list ->
        _uiState.update { it.copy(history = list) }
      }
    }
    viewModelScope.launch {
      downloadRepository.downloads.collect { list ->
        _uiState.update { it.copy(downloads = list) }
      }
    }
    viewModelScope.launch {
      settingsManager.settings.collect { settings ->
        _uiState.update { it.copy(settings = settings) }
        GeckoViewManager.setJavaScriptEnabled(settings.javaScriptEnabled)
      }
    }

    // Seed initial tab targeting the configured real homepage (default: https://www.google.com).
    val startUrl = settingsManager.settings.value.homeUrl
    tabManager.createAndSelectTab(initialUrl = startUrl, openSessionImmediately = false)
    pendingUrl = startUrl
  }

  private fun syncFromActiveTab(activeTab: TabManager.ManagedTab?, allTabs: List<TabSummary>) {
    if (activeTab == null) return
    if (activeTab.url.isNotBlank()) {
      autoRecoveredTabIds.remove(activeTab.id)
    }
    _geckoSession.value = activeTab.session
    _uiState.update { state ->
      state.copy(
        currentUrl = activeTab.url,
        displayHost = activeTab.displayHost,
        pageTitle = activeTab.title,
        isLoading = activeTab.isLoading,
        progress = activeTab.progress,
        canGoBack = activeTab.canGoBack,
        canGoForward = activeTab.canGoForward,
        isSecure = activeTab.isSecure,
        isBookmarked = state.bookmarks.any { it.url == activeTab.url },
        activeTabId = activeTab.id,
        tabCount = allTabs.size.coerceAtLeast(1),
        tabs = allTabs,
      )
    }
  }

  private fun handleContentProcessTerminated(tabId: String, crashed: Boolean) {
    val active = tabManager.getActiveTab()
    if (active?.id != tabId) return

    val lastUrl = active.url
    if (lastUrl.isNotBlank() && autoRecoveredTabIds.add(tabId)) {
      try {
        val fresh = tabManager.recreateSessionForTab(tabId)
        _geckoSession.value = fresh
        if (fresh != null) {
          fresh.loadUri(lastUrl)
          return
        }
      } catch (t: Throwable) {
        Log.e(TAG, "Failed to recover GeckoSession for tab $tabId", t)
      }
    }

    _uiState.update {
      it.copy(
        isEngineReady = false,
        isLoading = false,
        progress = 0,
        engineInitError = getApplication<Application>().getString(
          if (crashed) R.string.error_engine_crashed else R.string.error_engine_killed,
        ),
      )
    }
  }

  /**
   * Initializes Mozilla GeckoView lazily on the Android Main thread after the first Compose frame
   * renders so startup never blocks or crashes silently.
   */
  fun ensureEngineReady() {
    val active = tabManager.getActiveTab()
    if (active?.session?.isOpen == true) return
    _uiState.update { it.copy(engineInitError = null) }

    try {
      val fallbackUrl = pendingUrl ?: active?.url?.takeIf { it.isNotBlank() }
        ?: settingsManager.settings.value.homeUrl
      val session = tabManager.ensureSessionForActiveTab(fallbackUrl = fallbackUrl)
      _geckoSession.value = session
      _uiState.update { it.copy(isEngineReady = true, engineInitError = null) }

      val urlToLoad = pendingUrl
      pendingUrl = null
      if (!urlToLoad.isNullOrBlank()) {
        loadOnSession(session, urlToLoad)
      }
    } catch (t: Throwable) {
      Log.e(TAG, "Failed to initialize Mozilla GeckoView", t)
      _uiState.update {
        it.copy(
          isEngineReady = false,
          isLoading = false,
          progress = 0,
          engineInitError = t.localizedMessage ?: t::class.java.simpleName,
        )
      }
    }
  }

  fun submitOmnibox(rawInput: String) {
    closeOverlays()
    val intent = browserCore.resolveOmniboxInput(rawInput)
    when (intent) {
      NavigationIntent.Empty -> Unit
      is NavigationIntent.BlockedScheme -> {
        showNotice(
          message = getApplication<Application>().getString(R.string.error_unsupported_scheme),
          isError = true,
        )
      }
      is NavigationIntent.LoadUrl -> {
        val trimmedInput = rawInput.trim()
        val isExplicitUrl = trimmedInput.startsWith("http://", ignoreCase = true) ||
          trimmedInput.startsWith("https://", ignoreCase = true)
        val targetEngine = settingsManager.settings.value.searchEngine
        val finalUrl = if (
          !isExplicitUrl &&
          intent.url.startsWith(SearchEngine.GOOGLE.queryPrefix) &&
          targetEngine != SearchEngine.GOOGLE
        ) {
          val encoded = URLEncoder.encode(trimmedInput, StandardCharsets.UTF_8.toString())
          "${targetEngine.queryPrefix}$encoded"
        } else {
          intent.url
        }
        navigateToUrl(finalUrl)
      }
    }
  }

  /**
   * Queues an external cold-start URL without blocking Activity.onCreate() with GeckoRuntime init.
   */
  fun queueInitialUrl(url: String) {
    if (!browserCore.isAllowedNavigationScheme(url)) {
      showNotice(
        message = getApplication<Application>().getString(R.string.error_unsupported_scheme),
        isError = true,
      )
      return
    }
    val active = tabManager.getActiveTab()
    if (active != null) {
      if (active.url != url) active.title = ""
      active.url = url
      active.displayHost = browserCore.formatDisplayHost(url)
      active.isLoading = true
      active.progress = 10
    }
    pendingUrl = url
    _uiState.update {
      it.copy(
        currentUrl = url,
        displayHost = browserCore.formatDisplayHost(url),
        pageTitle = "",
        isLoading = true,
        progress = 10,
        isBookmarked = it.bookmarks.any { b -> b.url == url },
        noticeMessage = null,
        isErrorNotice = false,
      )
    }
  }

  fun navigateToUrl(url: String) {
    closeOverlays()
    if (!browserCore.isAllowedNavigationScheme(url)) {
      showNotice(
        message = getApplication<Application>().getString(R.string.error_unsupported_scheme),
        isError = true,
      )
      return
    }

    val active = tabManager.getActiveTab()
    val urlChanged = active?.url != url
    if (active != null) {
      if (urlChanged) active.title = ""
      active.url = url
      active.displayHost = browserCore.formatDisplayHost(url)
      active.isLoading = true
      active.progress = 10
      active.stoppedByUser = false
      active.loadErrorReported = false
    }
    _uiState.update {
      it.copy(
        currentUrl = url,
        displayHost = browserCore.formatDisplayHost(url),
        pageTitle = if (urlChanged) "" else it.pageTitle,
        isLoading = true,
        progress = 10,
        isBookmarked = it.bookmarks.any { b -> b.url == url },
        noticeMessage = null,
        isErrorNotice = false,
      )
    }

    val session = active?.session
    if (session != null && session.isOpen) {
      loadOnSession(session, url)
    } else {
      pendingUrl = url
      ensureEngineReady()
    }
  }

  private fun loadOnSession(session: GeckoSession, url: String) {
    try {
      session.loadUri(url)
    } catch (t: Throwable) {
      Log.e(TAG, "Failed to load URI in GeckoView: $url", t)
      _uiState.update {
        it.copy(
          isLoading = false,
          progress = 0,
        )
      }
      showNotice(
        message = getApplication<Application>().getString(R.string.error_load_failed),
        isError = true,
      )
    }
  }

  fun goBack(): Boolean {
    if (_uiState.value.isMenuOpen || _uiState.value.activePanel != ActivePanel.NONE) {
      closeOverlays()
      return true
    }
    val session = _geckoSession.value
    return if (_uiState.value.canGoBack && session != null) {
      session.goBack()
      true
    } else {
      false
    }
  }

  fun goForward() {
    closeOverlays()
    val session = _geckoSession.value
    if (_uiState.value.canGoForward && session != null) {
      session.goForward()
    }
  }

  fun reloadOrStop() {
    closeOverlays()
    val state = _uiState.value
    val session = _geckoSession.value ?: return
    if (state.isLoading) {
      tabManager.getActiveTab()?.let {
        it.stoppedByUser = true
        it.isLoading = false
        it.progress = 0
      }
      session.stop()
      _uiState.update { it.copy(isLoading = false, progress = 0) }
    } else if (state.currentUrl.isNotBlank()) {
      tabManager.getActiveTab()?.let {
        it.stoppedByUser = false
        it.loadErrorReported = false
      }
      _uiState.update {
        it.copy(
          isLoading = true,
          progress = 10,
          noticeMessage = null,
          isErrorNotice = false,
        )
      }
      session.reload()
    }
  }

  fun retryCurrentPage() {
    val active = tabManager.getActiveTab() ?: return
    autoRecoveredTabIds.remove(active.id)
    val current = _uiState.value.currentUrl.ifBlank { settingsManager.settings.value.homeUrl }
    if (_geckoSession.value == null || _geckoSession.value?.isOpen != true) {
      pendingUrl = current
      ensureEngineReady()
    } else {
      navigateToUrl(current)
    }
  }

  fun goHome() {
    navigateToUrl(settingsManager.settings.value.homeUrl)
  }

  fun toggleBookmarkCurrentPage() {
    val state = _uiState.value
    val url = state.currentUrl
    if (url.isBlank()) return
    val title = state.pageTitle.ifBlank { state.displayHost.ifBlank { url } }
    viewModelScope.launch {
      val added = bookmarkRepository.toggleBookmark(url, title)
      showNotice(
        message = getApplication<Application>().getString(
          if (added) R.string.notice_bookmark_added else R.string.notice_bookmark_removed,
        ),
        isError = false,
      )
    }
  }

  fun deleteBookmark(id: Long) {
    viewModelScope.launch { bookmarkRepository.deleteBookmark(id) }
  }

  fun deleteHistoryItem(id: Long) {
    viewModelScope.launch { historyRepository.deleteItem(id) }
  }

  fun clearHistory() {
    viewModelScope.launch {
      historyRepository.clearAll()
      showNotice(
        message = getApplication<Application>().getString(R.string.settings_cleared),
        isError = false,
      )
    }
  }

  private fun startDownload(url: String, mimeType: String?, contentLength: Long) {
    viewModelScope.launch {
      val fileName = downloadRepository.enqueueDownload(url, mimeType, contentLength)
      if (fileName != null) {
        showNotice(
          message = getApplication<Application>().getString(R.string.notice_download_started, fileName),
          isError = false,
        )
      } else {
        showNotice(
          message = getApplication<Application>().getString(R.string.notice_download_failed),
          isError = true,
        )
      }
    }
  }

  fun removeDownload(id: Long) {
    viewModelScope.launch { downloadRepository.removeRecord(id) }
  }

  fun clearDownloads() {
    viewModelScope.launch { downloadRepository.clearAll() }
  }

  fun setAppearanceMode(mode: AppearanceMode) {
    settingsManager.setAppearanceMode(mode)
  }

  fun setSearchEngine(engine: SearchEngine) {
    settingsManager.setSearchEngine(engine)
  }

  fun setHomeUrl(rawInput: String) {
    val intent = browserCore.resolveOmniboxInput(rawInput)
    if (intent is NavigationIntent.LoadUrl) {
      settingsManager.setHomeUrl(intent.url)
    }
  }

  fun setJavaScriptEnabled(enabled: Boolean) {
    settingsManager.setJavaScriptEnabled(enabled)
  }

  fun setShowBookmarkButton(show: Boolean) {
    settingsManager.setShowBookmarkButton(show)
  }

  fun setShowHomeButton(show: Boolean) {
    settingsManager.setShowHomeButton(show)
  }

  fun setShowBookmarksInMenu(show: Boolean) {
    settingsManager.setShowBookmarksInMenu(show)
  }

  fun setShowHistoryInMenu(show: Boolean) {
    settingsManager.setShowHistoryInMenu(show)
  }

  fun setShowDownloadsInMenu(show: Boolean) {
    settingsManager.setShowDownloadsInMenu(show)
  }

  fun toggleMenu() {
    _uiState.update {
      it.copy(
        isMenuOpen = !it.isMenuOpen,
        activePanel = if (!it.isMenuOpen) ActivePanel.NONE else it.activePanel,
      )
    }
  }

  fun closeMenu() {
    _uiState.update { it.copy(isMenuOpen = false) }
  }

  fun openPanel(panel: ActivePanel) {
    if (panel == ActivePanel.DOWNLOADS) {
      viewModelScope.launch { downloadRepository.load() }
    }
    _uiState.update { it.copy(isMenuOpen = false, activePanel = panel) }
  }

  fun toggleTabSwitcher() {
    _uiState.update {
      it.copy(
        isMenuOpen = false,
        activePanel = if (it.activePanel == ActivePanel.TABS) ActivePanel.NONE else ActivePanel.TABS,
      )
    }
  }

  fun closeOverlays() {
    _uiState.update { it.copy(isMenuOpen = false, activePanel = ActivePanel.NONE) }
  }

  fun openNewTab() {
    closeOverlays()
    try {
      val homeUrl = settingsManager.settings.value.homeUrl
      tabManager.createAndSelectTab(
        initialUrl = homeUrl,
        openSessionImmediately = _uiState.value.isEngineReady,
      )
      if (!_uiState.value.isEngineReady) {
        pendingUrl = homeUrl
        ensureEngineReady()
      }
    } catch (t: Throwable) {
      Log.e(TAG, "Failed to open new tab", t)
      _uiState.update { it.copy(engineInitError = t.localizedMessage ?: t::class.java.simpleName) }
    }
  }

  fun selectTab(tabId: String) {
    closeOverlays()
    try {
      tabManager.selectTab(tabId)
    } catch (t: Throwable) {
      Log.e(TAG, "Failed to switch tab", t)
    }
  }

  fun closeTab(tabId: String) {
    try {
      tabManager.closeTab(tabId, defaultNewTabUrl = settingsManager.settings.value.homeUrl)
    } catch (t: Throwable) {
      Log.e(TAG, "Failed to close tab", t)
    }
  }

  private fun showNotice(message: String, isError: Boolean) {
    _uiState.update { it.copy(noticeMessage = message, isErrorNotice = isError) }
  }

  fun dismissNotice() {
    _uiState.update { it.copy(noticeMessage = null, isErrorNotice = false) }
  }

  override fun onCleared() {
    tabManager.disposeAll()
    _geckoSession.value = null
    val scopeJob = viewModelScope.coroutineContext[Job]
    if (scopeJob != null && !scopeJob.isCompleted) {
      scopeJob.invokeOnCompletion { runCatching { dbHelper.close() } }
    } else {
      runCatching { dbHelper.close() }
    }
    super.onCleared()
  }

  companion object {
    private const val TAG = "PandaFoxVM"
  }
}
