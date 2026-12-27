package com.example.data

import android.content.ContentValues
import com.example.model.BookmarkItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

class BookmarkRepository(private val dbHelper: BrowserDatabaseHelper) {
  private val _bookmarks = MutableStateFlow<List<BookmarkItem>>(emptyList())
  val bookmarks: StateFlow<List<BookmarkItem>> = _bookmarks.asStateFlow()

  suspend fun load() = withContext(Dispatchers.IO) {
    _bookmarks.value = queryAll()
  }

  suspend fun toggleBookmark(url: String, title: String): Boolean = withContext(Dispatchers.IO) {
    val cleanUrl = url.trim()
    if (cleanUrl.isBlank() || cleanUrl.equals("about:blank", ignoreCase = true)) {
      return@withContext false
    }
    val db = dbHelper.writableDatabase
    val existing = db.query(
      BrowserDatabaseHelper.TABLE_BOOKMARKS,
      arrayOf("id"),
      "url = ?",
      arrayOf(cleanUrl),
      null,
      null,
      null,
    ).use { cursor -> cursor.moveToFirst() }

    val added = if (existing) {
      db.delete(BrowserDatabaseHelper.TABLE_BOOKMARKS, "url = ?", arrayOf(cleanUrl))
      false
    } else {
      val values = ContentValues().apply {
        put("url", cleanUrl)
        put("title", title.ifBlank { cleanUrl })
        put("created_at", System.currentTimeMillis())
      }
      db.insert(BrowserDatabaseHelper.TABLE_BOOKMARKS, null, values)
      true
    }
    _bookmarks.value = queryAll()
    added
  }

  suspend fun deleteBookmark(id: Long) = withContext(Dispatchers.IO) {
    dbHelper.writableDatabase.delete(
      BrowserDatabaseHelper.TABLE_BOOKMARKS,
      "id = ?",
      arrayOf(id.toString()),
    )
    _bookmarks.value = queryAll()
  }

  fun isBookmarked(url: String): Boolean = _bookmarks.value.any { it.url == url }

  private fun queryAll(): List<BookmarkItem> {
    val items = mutableListOf<BookmarkItem>()
    dbHelper.readableDatabase.query(
      BrowserDatabaseHelper.TABLE_BOOKMARKS,
      arrayOf("id", "url", "title", "created_at"),
      null,
      null,
      null,
      null,
      "created_at DESC",
    ).use { cursor ->
      val idIdx = cursor.getColumnIndexOrThrow("id")
      val urlIdx = cursor.getColumnIndexOrThrow("url")
      val titleIdx = cursor.getColumnIndexOrThrow("title")
      val createdIdx = cursor.getColumnIndexOrThrow("created_at")
      while (cursor.moveToNext()) {
        items.add(
          BookmarkItem(
            id = cursor.getLong(idIdx),
            url = cursor.getString(urlIdx),
            title = cursor.getString(titleIdx),
            createdAt = cursor.getLong(createdIdx),
          ),
        )
      }
    }
    return items
  }
}
