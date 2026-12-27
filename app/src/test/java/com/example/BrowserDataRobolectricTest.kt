package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.BookmarkRepository
import com.example.data.BrowserDatabaseHelper
import com.example.data.HistoryRepository
import com.example.data.SettingsManager
import com.example.model.AppearanceMode
import com.example.model.SearchEngine
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BrowserDataRobolectricTest {

  private lateinit var context: Context
  private lateinit var dbHelper: BrowserDatabaseHelper

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    context.deleteDatabase(BrowserDatabaseHelper.DB_NAME)
    context.getSharedPreferences("pandafox_settings", Context.MODE_PRIVATE).edit().clear().commit()
    dbHelper = BrowserDatabaseHelper(context)
  }

  @After
  fun tearDown() {
    dbHelper.close()
  }

  @Test
  fun `settings persist across manager instances`() {
    val writer = SettingsManager(context)
    writer.setAppearanceMode(AppearanceMode.DARK)
    writer.setSearchEngine(SearchEngine.DUCKDUCKGO)
    writer.setShowBookmarkButton(false)
    writer.setShowHomeButton(false)
    writer.setShowBookmarksInMenu(false)
    writer.setShowHistoryInMenu(false)
    writer.setShowDownloadsInMenu(false)

    val reader = SettingsManager(context).settings.value
    assertEquals(AppearanceMode.DARK, reader.appearanceMode)
    assertEquals(SearchEngine.DUCKDUCKGO, reader.searchEngine)
    assertFalse(reader.showBookmarkButton)
    assertFalse(reader.showHomeButton)
    assertFalse(reader.showBookmarksInMenu)
    assertFalse(reader.showHistoryInMenu)
    assertFalse(reader.showDownloadsInMenu)
  }

  @Test
  fun `bookmarks toggle persist and ignore about blank`() = runTest {
    val repo = BookmarkRepository(dbHelper)
    assertFalse(repo.toggleBookmark("about:blank", "Blank"))

    assertTrue(repo.toggleBookmark("https://www.mozilla.org", "Mozilla"))
    assertTrue(repo.isBookmarked("https://www.mozilla.org"))
    assertEquals(1, repo.bookmarks.value.size)

    val reloaded = BookmarkRepository(dbHelper)
    reloaded.load()
    assertEquals(1, reloaded.bookmarks.value.size)
    assertEquals("Mozilla", reloaded.bookmarks.value.first().title)

    assertFalse(reloaded.toggleBookmark("https://www.mozilla.org", "Mozilla"))
    assertTrue(reloaded.bookmarks.value.isEmpty())
  }

  @Test
  fun `history deduplicates consecutive visits updates title and clears`() = runTest {
    val repo = HistoryRepository(dbHelper)
    repo.recordVisit("about:blank", "Blank")
    assertTrue(repo.history.value.isEmpty())

    repo.recordVisit("https://example.com", "")
    repo.recordVisit("https://example.com", "Example Domain")
    assertEquals(1, repo.history.value.size)
    assertEquals("Example Domain", repo.history.value.first().title)

    repo.recordVisit("https://mozilla.org", "Mozilla")
    assertEquals(2, repo.history.value.size)

    val firstId = repo.history.value.first().id
    repo.deleteItem(firstId)
    assertEquals(1, repo.history.value.size)

    repo.clearAll()
    assertTrue(repo.history.value.isEmpty())
  }
}
