package com.example.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Lightweight SQLite database backing PandaFox Alpha's bookmarks, history, and downloads.
 * Uses Android's built-in SQLite API to avoid extra ORM dependencies and keep overhead low.
 */
class BrowserDatabaseHelper(context: Context) :
  SQLiteOpenHelper(context.applicationContext, DB_NAME, null, DB_VERSION) {

  override fun onCreate(db: SQLiteDatabase) {
    db.execSQL(
      """
      CREATE TABLE $TABLE_BOOKMARKS (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        url TEXT NOT NULL UNIQUE,
        title TEXT NOT NULL,
        created_at INTEGER NOT NULL
      )
      """.trimIndent(),
    )
    db.execSQL(
      """
      CREATE TABLE $TABLE_HISTORY (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        url TEXT NOT NULL,
        title TEXT NOT NULL,
        visited_at INTEGER NOT NULL
      )
      """.trimIndent(),
    )
    db.execSQL(
      "CREATE INDEX idx_history_visited_at ON $TABLE_HISTORY (visited_at DESC)",
    )
    db.execSQL(
      """
      CREATE TABLE $TABLE_DOWNLOADS (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        system_download_id INTEGER NOT NULL,
        file_name TEXT NOT NULL,
        url TEXT NOT NULL,
        mime_type TEXT,
        size_bytes INTEGER NOT NULL,
        status TEXT NOT NULL,
        created_at INTEGER NOT NULL
      )
      """.trimIndent(),
    )
  }

  override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
    // Future schema migrations go here.
  }

  companion object {
    const val DB_NAME = "pandafox_browser.db"
    const val DB_VERSION = 1

    const val TABLE_BOOKMARKS = "bookmarks"
    const val TABLE_HISTORY = "history"
    const val TABLE_DOWNLOADS = "downloads"
  }
}
