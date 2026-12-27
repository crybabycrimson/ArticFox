package com.example.data

import android.content.ContentValues
import com.example.model.HistoryItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

class HistoryRepository(private val dbHelper: BrowserDatabaseHelper) {
  private val _history = MutableStateFlow<List<HistoryItem>>(emptyList())
  val history: StateFlow<List<HistoryItem>> = _history.asStateFlow()

  suspend fun load() = withContext(Dispatchers.IO) {
    _history.value = queryAll()
  }

  suspend fun recordVisit(url: String, title: String) = withContext(Dispatchers.IO) {
    val cleanUrl = url.trim()
    if (cleanUrl.isBlank() || cleanUrl.equals("about:blank", ignoreCase = true)) return@withContext

    val db = dbHelper.writableDatabase
    val latest = db.query(
      BrowserDatabaseHelper.TABLE_HISTORY,
      arrayOf("id", "url", "title"),
      null,
      null,
      null,
      null,
      "visited_at DESC",
      "1",
    ).use { cursor ->
      if (cursor.moveToFirst()) {
        Triple(cursor.getLong(0), cursor.getString(1), cursor.getString(2))
      } else {
        null
      }
    }

    val now = System.currentTimeMillis()
    val cleanTitle = title.ifBlank { cleanUrl }

    if (latest != null && latest.second == cleanUrl) {
      val values = ContentValues().apply {
        if (title.isNotBlank()) put("title", cleanTitle)
        put("visited_at", now)
      }
      db.update(
        BrowserDatabaseHelper.TABLE_HISTORY,
        values,
        "id = ?",
        arrayOf(latest.first.toString()),
      )
    } else {
      val values = ContentValues().apply {
        put("url", cleanUrl)
        put("title", cleanTitle)
        put("visited_at", now)
      }
      db.insert(BrowserDatabaseHelper.TABLE_HISTORY, null, values)
      // Cap history to 500 most recent entries to keep SQLite small.
      db.execSQL(
        """
        DELETE FROM ${BrowserDatabaseHelper.TABLE_HISTORY}
        WHERE id NOT IN (
          SELECT id FROM ${BrowserDatabaseHelper.TABLE_HISTORY}
          ORDER BY visited_at DESC
          LIMIT 500
        )
        """.trimIndent(),
      )
    }
    _history.value = queryAll()
  }

  suspend fun deleteItem(id: Long) = withContext(Dispatchers.IO) {
    dbHelper.writableDatabase.delete(
      BrowserDatabaseHelper.TABLE_HISTORY,
      "id = ?",
      arrayOf(id.toString()),
    )
    _history.value = queryAll()
  }

  suspend fun clearAll() = withContext(Dispatchers.IO) {
    dbHelper.writableDatabase.delete(BrowserDatabaseHelper.TABLE_HISTORY, null, null)
    _history.value = emptyList()
  }

  private fun queryAll(): List<HistoryItem> {
    val items = mutableListOf<HistoryItem>()
    dbHelper.readableDatabase.query(
      BrowserDatabaseHelper.TABLE_HISTORY,
      arrayOf("id", "url", "title", "visited_at"),
      null,
      null,
      null,
      null,
      "visited_at DESC",
      "200",
    ).use { cursor ->
      val idIdx = cursor.getColumnIndexOrThrow("id")
      val urlIdx = cursor.getColumnIndexOrThrow("url")
      val titleIdx = cursor.getColumnIndexOrThrow("title")
      val visitedIdx = cursor.getColumnIndexOrThrow("visited_at")
      while (cursor.moveToNext()) {
        items.add(
          HistoryItem(
            id = cursor.getLong(idIdx),
            url = cursor.getString(urlIdx),
            title = cursor.getString(titleIdx),
            visitedAt = cursor.getLong(visitedIdx),
          ),
        )
      }
    }
    return items
  }
}
