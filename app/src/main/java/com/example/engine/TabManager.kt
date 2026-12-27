package com.example.engine

import android.content.Context
import com.example.model.TabSummary
import org.mozilla.geckoview.GeckoSession
import java.util.UUID

/**
 * Owns browser tabs and coordinates each tab's real [GeckoSession] lifecycle.
 * Kept separate from Compose UI so tab switching and disposal stay leak-free.
 */
class TabManager(
  private val context: Context,
  private val isJavaScriptEnabled: () -> Boolean,
  private val isSchemeAllowed: (String) -> Boolean,
  private val formatDisplayHost: (String) -> String,
  private val onTabUpdated: (tabId: String, activeTab: ManagedTab?, allTabs: List<TabSummary>) -> Unit,
  private val onPageVisited: (url: String, title: String) -> Unit,
  private val onDownloadRequested: (url: String, mimeType: String?, contentLength: Long) -> Unit,
  private val onBlockedScheme: (String) -> Unit,
  private val onLoadError: (tabId: String, url: String) -> Unit,
  private val onContentProcessTerminated: (tabId: String, crashed: Boolean) -> Unit,
) {

  data class ManagedTab(
    val id: String,
    var session: GeckoSession?,
    var url: String = "",
    var displayHost: String = "",
    var title: String = "",
    var isLoading: Boolean = false,
    var progress: Int = 0,
    var canGoBack: Boolean = false,
    var canGoForward: Boolean = false,
    var isSecure: Boolean = false,
    var stoppedByUser: Boolean = false,
    var loadErrorReported: Boolean = false,
  ) {
    fun toSummary(): TabSummary = TabSummary(
      id = id,
      title = title.ifBlank { displayHost.ifBlank { "New tab" } },
      displayHost = displayHost,
      url = url,
      isLoading = isLoading,
      isSecure = isSecure,
    )
  }

  private val _tabs = mutableListOf<ManagedTab>()
  var activeTabId: String = ""
    private set

  fun getActiveTab(): ManagedTab? = _tabs.firstOrNull { it.id == activeTabId }

  fun getSummaries(): List<TabSummary> = _tabs.map { it.toSummary() }

  fun createAndSelectTab(initialUrl: String? = null, openSessionImmediately: Boolean = true): ManagedTab {
    val tabId = UUID.randomUUID().toString()
    val cleanUrl = initialUrl.orEmpty()
    val tab = ManagedTab(
      id = tabId,
      session = null,
      url = cleanUrl,
      displayHost = if (cleanUrl.isBlank()) "" else formatDisplayHost(cleanUrl),
      isLoading = cleanUrl.isNotBlank(),
      progress = if (cleanUrl.isNotBlank()) 10 else 0,
    )
    if (openSessionImmediately) {
      tab.session = createSessionForTab(tab)
    }
    _tabs.add(tab)
    activeTabId = tab.id
    notifyChange(tab.id)
    if (cleanUrl.isNotBlank()) {
      tab.session?.loadUri(cleanUrl)
    }
    return tab
  }

  fun ensureSessionForActiveTab(fallbackUrl: String? = null): GeckoSession {
    val current = getActiveTab() ?: createAndSelectTab(initialUrl = fallbackUrl, openSessionImmediately = false)
    val existing = current.session
    if (existing != null && existing.isOpen) {
      return existing
    }
    val fresh = createSessionForTab(current)
    current.session = fresh
    if (current.url.isBlank() && !fallbackUrl.isNullOrBlank()) {
      current.url = fallbackUrl
      current.displayHost = formatDisplayHost(fallbackUrl)
      current.isLoading = true
      current.progress = 10
    }
    notifyChange(current.id)
    return fresh
  }

  fun selectTab(tabId: String): ManagedTab? {
    val target = _tabs.firstOrNull { it.id == tabId } ?: return null
    activeTabId = target.id
    if (target.session == null || target.session?.isOpen != true) {
      target.session = createSessionForTab(target)
      if (target.url.isNotBlank()) {
        target.session?.loadUri(target.url)
      }
    }
    notifyChange(target.id)
    return target
  }

  fun closeTab(tabId: String, defaultNewTabUrl: String): ManagedTab {
    val index = _tabs.indexOfFirst { it.id == tabId }
    if (index == -1) {
      return getActiveTab() ?: createAndSelectTab(initialUrl = defaultNewTabUrl)
    }
    val removed = _tabs.removeAt(index)
    GeckoViewManager.disposeSession(removed.session)
    removed.session = null

    if (_tabs.isEmpty()) {
      return createAndSelectTab(initialUrl = defaultNewTabUrl)
    }
    if (activeTabId == tabId) {
      val nextIndex = (index - 1).coerceAtLeast(0)
      return selectTab(_tabs[nextIndex].id) ?: getActiveTab()!!
    }
    val active = getActiveTab()!!
    notifyChange(active.id)
    return active
  }

  fun recreateSessionForTab(tabId: String): GeckoSession? {
    val tab = _tabs.firstOrNull { it.id == tabId } ?: return null
    GeckoViewManager.disposeSession(tab.session)
    val fresh = createSessionForTab(tab)
    tab.session = fresh
    notifyChange(tab.id)
    return fresh
  }

  fun disposeAll() {
    _tabs.forEach { tab ->
      GeckoViewManager.disposeSession(tab.session)
      tab.session = null
    }
    _tabs.clear()
    activeTabId = ""
  }

  private fun createSessionForTab(tab: ManagedTab): GeckoSession {
    return GeckoViewManager.createSession(
      context = context,
      javaScriptEnabled = isJavaScriptEnabled(),
      isSchemeAllowed = isSchemeAllowed,
      callbacks = object : GeckoViewManager.SessionCallbacks {
        override fun onLocationChange(url: String) {
          val isBlank = url.isBlank() || url.equals("about:blank", ignoreCase = true)
          val normalizedUrl = if (isBlank) "" else url
          if (normalizedUrl != tab.url) {
            tab.title = ""
          }
          tab.url = normalizedUrl
          tab.displayHost = formatDisplayHost(url)
          tab.isSecure = if (isBlank) false else url.startsWith("https://", ignoreCase = true)
          notifyChange(tab.id)
          if (!isBlank) {
            onPageVisited(url, tab.title)
          }
        }

        override fun onCanGoBack(canGoBack: Boolean) {
          tab.canGoBack = canGoBack
          notifyChange(tab.id)
        }

        override fun onCanGoForward(canGoForward: Boolean) {
          tab.canGoForward = canGoForward
          notifyChange(tab.id)
        }

        override fun onPageStart(url: String) {
          val isBlank = url.isBlank() || url.equals("about:blank", ignoreCase = true)
          tab.stoppedByUser = false
          tab.loadErrorReported = false
          tab.isLoading = !isBlank
          tab.progress = if (isBlank) 0 else 10
          notifyChange(tab.id)
        }

        override fun onPageStop(success: Boolean) {
          val shouldReportFailure = !success &&
            !tab.stoppedByUser &&
            !tab.loadErrorReported &&
            tab.url.isNotBlank()
          tab.isLoading = false
          tab.progress = if (success) 100 else 0
          tab.stoppedByUser = false
          notifyChange(tab.id)
          if (shouldReportFailure) {
            tab.loadErrorReported = true
            onLoadError.invoke(tab.id, tab.url)
          } else if (success && tab.url.isNotBlank()) {
            onPageVisited(tab.url, tab.title)
          }
        }

        override fun onProgressChange(progress: Int) {
          tab.progress = progress.coerceIn(0, 100)
          notifyChange(tab.id)
        }

        override fun onSecurityChange(isSecure: Boolean) {
          tab.isSecure = isSecure
          notifyChange(tab.id)
        }

        override fun onTitleChange(title: String) {
          tab.title = title
          notifyChange(tab.id)
          if (tab.url.isNotBlank() && title.isNotBlank()) {
            onPageVisited(tab.url, title)
          }
        }

        override fun onNewTabRequested(uri: String) {
          createAndSelectTab(initialUrl = uri, openSessionImmediately = true)
        }

        override fun onDownloadRequested(uri: String, mimeType: String?, contentLength: Long) {
          onDownloadRequested.invoke(uri, mimeType, contentLength)
        }

        override fun onBlockedScheme(uri: String) {
          onBlockedScheme.invoke(uri)
        }

        override fun onLoadError(uri: String, errorCode: Int) {
          tab.isLoading = false
          tab.progress = 0
          tab.loadErrorReported = true
          notifyChange(tab.id)
          onLoadError.invoke(tab.id, uri.ifBlank { tab.url })
        }

        override fun onContentProcessTerminated(crashed: Boolean) {
          tab.isLoading = false
          tab.progress = 0
          notifyChange(tab.id)
          onContentProcessTerminated.invoke(tab.id, crashed)
        }
      },
    )
  }

  private fun notifyChange(updatedTabId: String) {
    onTabUpdated(updatedTabId, getActiveTab(), getSummaries())
  }
}
