package com.example.model

import androidx.compose.runtime.Immutable

enum class ActivePanel {
  NONE,
  TABS,
  HISTORY,
  BOOKMARKS,
  DOWNLOADS,
  SETTINGS,
}

enum class AppearanceMode(val labelRes: Int, val descRes: Int) {
  LIGHT(com.example.R.string.appearance_light, com.example.R.string.appearance_light_desc),
  DARK(com.example.R.string.appearance_dark, com.example.R.string.appearance_dark_desc),
  SYSTEM(com.example.R.string.appearance_system, com.example.R.string.appearance_system_desc),
}

enum class SearchEngine(
  val label: String,
  val queryPrefix: String,
) {
  GOOGLE("Google", "https://www.google.com/search?q="),
  DUCKDUCKGO("DuckDuckGo", "https://duckduckgo.com/?q="),
  BING("Bing", "https://www.bing.com/search?q="),
  BRAVE("Brave Search", "https://search.brave.com/search?q="),
}

@Immutable
data class BrowserSettings(
  val appearanceMode: AppearanceMode = AppearanceMode.SYSTEM,
  val searchEngine: SearchEngine = SearchEngine.GOOGLE,
  val homeUrl: String = "https://www.google.com",
  val javaScriptEnabled: Boolean = true,
  val showBookmarkButton: Boolean = true,
  val showHomeButton: Boolean = true,
  val showBookmarksInMenu: Boolean = true,
  val showHistoryInMenu: Boolean = true,
  val showDownloadsInMenu: Boolean = true,
)

@Immutable
data class TabSummary(
  val id: String,
  val title: String,
  val displayHost: String,
  val url: String,
  val isLoading: Boolean,
  val isSecure: Boolean,
)

@Immutable
data class BookmarkItem(
  val id: Long,
  val url: String,
  val title: String,
  val createdAt: Long,
)

@Immutable
data class HistoryItem(
  val id: Long,
  val url: String,
  val title: String,
  val visitedAt: Long,
)

@Immutable
data class DownloadItem(
  val id: Long,
  val systemDownloadId: Long,
  val fileName: String,
  val url: String,
  val mimeType: String?,
  val sizeBytes: Long,
  val status: String,
  val createdAt: Long,
)

@Immutable
data class BrowserUiState(
  val currentUrl: String = "",
  val displayHost: String = "",
  val pageTitle: String = "",
  val isLoading: Boolean = false,
  val progress: Int = 0,
  val canGoBack: Boolean = false,
  val canGoForward: Boolean = false,
  val isSecure: Boolean = false,
  val isBookmarked: Boolean = false,
  val isEngineReady: Boolean = false,
  val engineInitError: String? = null,
  val noticeMessage: String? = null,
  val isErrorNotice: Boolean = false,
  val activeTabId: String = "",
  val tabCount: Int = 1,
  val tabs: List<TabSummary> = emptyList(),
  val bookmarks: List<BookmarkItem> = emptyList(),
  val history: List<HistoryItem> = emptyList(),
  val downloads: List<DownloadItem> = emptyList(),
  val settings: BrowserSettings = BrowserSettings(),
  val isMenuOpen: Boolean = false,
  val activePanel: ActivePanel = ActivePanel.NONE,
)
