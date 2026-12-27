package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.model.AppearanceMode
import com.example.model.BrowserSettings
import com.example.ui.components.BrowserMenuOverlay
import com.example.ui.components.BrowserToolbar
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.PandaFoxTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class BrowserUiRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  fun `single row toolbar displays controls and honors home visibility and nav state`() {
    var backClicked = 0
    var reloadClicked = 0
    var menuClicked = 0

    composeTestRule.setContent {
      PandaFoxTheme(appearanceMode = AppearanceMode.DARK) {
        BrowserToolbar(
          currentUrl = "https://example.com",
          displayHost = "example.com",
          isSecure = true,
          isLoading = false,
          progress = 100,
          canGoBack = true,
          canGoForward = false,
          isBookmarked = false,
          showHomeButton = true,
          showBookmarkButton = true,
          tabCount = 2,
          onBack = { backClicked++ },
          onForward = {},
          onReloadOrStop = { reloadClicked++ },
          onHome = {},
          onToggleBookmark = {},
          onTabsClick = {},
          onMenuClick = { menuClicked++ },
          onSubmitAddress = {},
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("nav_back_button").assertIsDisplayed().assertIsEnabled().performClick()
    composeTestRule.onNodeWithTag("nav_forward_button").assertIsDisplayed().assertIsNotEnabled()
    composeTestRule.onNodeWithTag("nav_home_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("address_bar_input").assertIsDisplayed()
    composeTestRule.onNodeWithTag("nav_reload_stop_button").assertIsDisplayed().performClick()
    composeTestRule.onNodeWithTag("nav_tabs_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("nav_menu_button").assertIsDisplayed().performClick()

    assertEquals(1, backClicked)
    assertEquals(1, reloadClicked)
    assertEquals(1, menuClicked)
  }

  @Test
  @Config(sdk = [36], qualifiers = "w320dp-h480dp-mdpi")
  fun `address bar stays displayed on ultra narrow viewport`() {
    composeTestRule.setContent {
      PandaFoxTheme(appearanceMode = AppearanceMode.LIGHT) {
        BrowserToolbar(
          currentUrl = "https://example.com",
          displayHost = "example.com",
          isSecure = true,
          isLoading = false,
          progress = 100,
          canGoBack = true,
          canGoForward = true,
          isBookmarked = false,
          showHomeButton = true,
          showBookmarkButton = true,
          tabCount = 1,
          onBack = {},
          onForward = {},
          onReloadOrStop = {},
          onHome = {},
          onToggleBookmark = {},
          onTabsClick = {},
          onMenuClick = {},
          onSubmitAddress = {},
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("address_bar_input").assertIsDisplayed()
    composeTestRule.onNodeWithTag("nav_menu_button").assertIsDisplayed()
  }

  @Test
  fun `overflow menu hides bookmarks entry when disabled`() {
    composeTestRule.setContent {
      PandaFoxTheme(appearanceMode = AppearanceMode.LIGHT) {
        BrowserMenuOverlay(
          visible = true,
          showHistory = true,
          showBookmarks = false,
          showDownloads = true,
          onDismiss = {},
          onNewTab = {},
          onHistory = {},
          onBookmarks = {},
          onDownloads = {},
          onSettings = {},
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("menu_new_tab_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("menu_history_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("menu_bookmarks_button").assertDoesNotExist()
    composeTestRule.onNodeWithTag("menu_downloads_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("menu_settings_button").assertIsDisplayed()
  }

  @Test
  fun `settings screen toggles appearance and menu bookmark visibility`() {
    var selectedMode: AppearanceMode? = null
    var bookmarksInMenu: Boolean? = null

    composeTestRule.setContent {
      PandaFoxTheme(appearanceMode = AppearanceMode.SYSTEM) {
        SettingsScreen(
          settings = BrowserSettings(),
          bookmarkCount = 3,
          onNavigateBack = {},
          onSelectAppearanceMode = { selectedMode = it },
          onSetShowBookmarkButton = {},
          onSetShowHomeButton = {},
          onSetShowBookmarksInMenu = { bookmarksInMenu = it },
          onSetShowHistoryInMenu = {},
          onSetShowDownloadsInMenu = {},
          onManageBookmarks = {},
          onSelectSearchEngine = {},
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("appearance_dark_option").performClick()
    composeTestRule.onNode(hasScrollToIndexAction())
      .performScrollToNode(hasTestTag("settings_show_bookmarks_in_menu_switch"))
    composeTestRule.onNodeWithTag("settings_show_bookmarks_in_menu_switch").performClick()
    composeTestRule.waitForIdle()

    assertEquals(AppearanceMode.DARK, selectedMode)
    assertTrue(bookmarksInMenu == false)
  }
}
