package com.example.data

import android.content.Context
import com.example.model.AppearanceMode
import com.example.model.BrowserSettings
import com.example.model.SearchEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsManager(context: Context) {
  private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  private val _settings = MutableStateFlow(readSettings())
  val settings: StateFlow<BrowserSettings> = _settings.asStateFlow()

  private fun readSettings(): BrowserSettings {
    val appearanceName = prefs.getString(KEY_APPEARANCE_MODE, AppearanceMode.SYSTEM.name)
    val appearanceMode = AppearanceMode.entries.firstOrNull { it.name == appearanceName }
      ?: AppearanceMode.SYSTEM
    val engineName = prefs.getString(KEY_SEARCH_ENGINE, SearchEngine.GOOGLE.name)
    val searchEngine = SearchEngine.entries.firstOrNull { it.name == engineName } ?: SearchEngine.GOOGLE
    val homeUrl = prefs.getString(KEY_HOME_URL, DEFAULT_HOME_URL)?.takeIf { it.isNotBlank() }
      ?: DEFAULT_HOME_URL
    val javaScriptEnabled = prefs.getBoolean(KEY_JS_ENABLED, true)
    return BrowserSettings(
      appearanceMode = appearanceMode,
      searchEngine = searchEngine,
      homeUrl = homeUrl,
      javaScriptEnabled = javaScriptEnabled,
      showBookmarkButton = prefs.getBoolean(KEY_SHOW_BOOKMARK_BUTTON, true),
      showHomeButton = prefs.getBoolean(KEY_SHOW_HOME_BUTTON, true),
      showBookmarksInMenu = prefs.getBoolean(KEY_SHOW_BOOKMARKS_IN_MENU, true),
      showHistoryInMenu = prefs.getBoolean(KEY_SHOW_HISTORY_IN_MENU, true),
      showDownloadsInMenu = prefs.getBoolean(KEY_SHOW_DOWNLOADS_IN_MENU, true),
    )
  }

  fun setAppearanceMode(mode: AppearanceMode) {
    prefs.edit().putString(KEY_APPEARANCE_MODE, mode.name).apply()
    _settings.value = _settings.value.copy(appearanceMode = mode)
  }

  fun setSearchEngine(engine: SearchEngine) {
    prefs.edit().putString(KEY_SEARCH_ENGINE, engine.name).apply()
    _settings.value = _settings.value.copy(searchEngine = engine)
  }

  fun setHomeUrl(url: String) {
    val trimmed = url.trim().ifBlank { DEFAULT_HOME_URL }
    prefs.edit().putString(KEY_HOME_URL, trimmed).apply()
    _settings.value = _settings.value.copy(homeUrl = trimmed)
  }

  fun setJavaScriptEnabled(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_JS_ENABLED, enabled).apply()
    _settings.value = _settings.value.copy(javaScriptEnabled = enabled)
  }

  fun setShowBookmarkButton(show: Boolean) {
    prefs.edit().putBoolean(KEY_SHOW_BOOKMARK_BUTTON, show).apply()
    _settings.value = _settings.value.copy(showBookmarkButton = show)
  }

  fun setShowHomeButton(show: Boolean) {
    prefs.edit().putBoolean(KEY_SHOW_HOME_BUTTON, show).apply()
    _settings.value = _settings.value.copy(showHomeButton = show)
  }

  fun setShowBookmarksInMenu(show: Boolean) {
    prefs.edit().putBoolean(KEY_SHOW_BOOKMARKS_IN_MENU, show).apply()
    _settings.value = _settings.value.copy(showBookmarksInMenu = show)
  }

  fun setShowHistoryInMenu(show: Boolean) {
    prefs.edit().putBoolean(KEY_SHOW_HISTORY_IN_MENU, show).apply()
    _settings.value = _settings.value.copy(showHistoryInMenu = show)
  }

  fun setShowDownloadsInMenu(show: Boolean) {
    prefs.edit().putBoolean(KEY_SHOW_DOWNLOADS_IN_MENU, show).apply()
    _settings.value = _settings.value.copy(showDownloadsInMenu = show)
  }

  companion object {
    private const val PREFS_NAME = "pandafox_settings"
    private const val KEY_APPEARANCE_MODE = "appearance_mode"
    private const val KEY_SEARCH_ENGINE = "search_engine"
    private const val KEY_HOME_URL = "home_url"
    private const val KEY_JS_ENABLED = "javascript_enabled"
    private const val KEY_SHOW_BOOKMARK_BUTTON = "show_bookmark_button"
    private const val KEY_SHOW_HOME_BUTTON = "show_home_button"
    private const val KEY_SHOW_BOOKMARKS_IN_MENU = "show_bookmarks_in_menu"
    private const val KEY_SHOW_HISTORY_IN_MENU = "show_history_in_menu"
    private const val KEY_SHOW_DOWNLOADS_IN_MENU = "show_downloads_in_menu"
    const val DEFAULT_HOME_URL = "https://www.google.com"
  }
}
