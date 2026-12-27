package com.example.data

import android.app.DownloadManager
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.webkit.URLUtil
import com.example.model.DownloadItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

class DownloadRepository(
  private val context: Context,
  private val dbHelper: BrowserDatabaseHelper,
) {
  private val _downloads = MutableStateFlow<List<DownloadItem>>(emptyList())
  val downloads: StateFlow<List<DownloadItem>> = _downloads.asStateFlow()

  suspend fun load() = withContext(Dispatchers.IO) {
    refreshStatuses()
    _downloads.value = queryAll()
  }

  suspend fun enqueueDownload(
    url: String,
    mimeType: String?,
    contentLength: Long,
  ): String? = withContext(Dispatchers.IO) {
    val fileName = URLUtil.guessFileName(url, null, mimeType)
      .ifBlank { "download" }
    return@withContext try {
      val manager = context.getSystemService(DownloadManager::class.java)
      val request = DownloadManager.Request(Uri.parse(url)).apply {
        setTitle(fileName)
        if (!mimeType.isNullOrBlank()) setMimeType(mimeType)
        setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
        setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
      }
      val systemId = manager.enqueue(request)
      val values = ContentValues().apply {
        put("system_download_id", systemId)
        put("file_name", fileName)
        put("url", url)
        put("mime_type", mimeType)
        put("size_bytes", contentLength.coerceAtLeast(0L))
        put("status", STATUS_IN_PROGRESS)
        put("created_at", System.currentTimeMillis())
      }
      dbHelper.writableDatabase.insert(BrowserDatabaseHelper.TABLE_DOWNLOADS, null, values)
      _downloads.value = queryAll()
      fileName
    } catch (_: Throwable) {
      null
    }
  }

  suspend fun removeRecord(id: Long) = withContext(Dispatchers.IO) {
    dbHelper.writableDatabase.delete(
      BrowserDatabaseHelper.TABLE_DOWNLOADS,
      "id = ?",
      arrayOf(id.toString()),
    )
    _downloads.value = queryAll()
  }

  suspend fun clearAll() = withContext(Dispatchers.IO) {
    dbHelper.writableDatabase.delete(BrowserDatabaseHelper.TABLE_DOWNLOADS, null, null)
    _downloads.value = emptyList()
  }

  private fun refreshStatuses() {
    val manager = context.getSystemService(DownloadManager::class.java) ?: return
    val current = queryAll()
    val db = dbHelper.writableDatabase
    current.forEach { item ->
      if (item.systemDownloadId < 0L) return@forEach
      val query = DownloadManager.Query().setFilterById(item.systemDownloadId)
      runCatching {
        manager.query(query)?.use { cursor ->
          if (cursor.moveToFirst()) {
            val statusCode = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
            val mapped = when (statusCode) {
              DownloadManager.STATUS_SUCCESSFUL -> STATUS_COMPLETED
              DownloadManager.STATUS_FAILED -> STATUS_FAILED
              else -> STATUS_IN_PROGRESS
            }
            if (mapped != item.status) {
              val values = ContentValues().apply { put("status", mapped) }
              db.update(
                BrowserDatabaseHelper.TABLE_DOWNLOADS,
                values,
                "id = ?",
                arrayOf(item.id.toString()),
              )
            }
          }
        }
      }
    }
  }

  private fun queryAll(): List<DownloadItem> {
    val items = mutableListOf<DownloadItem>()
    dbHelper.readableDatabase.query(
      BrowserDatabaseHelper.TABLE_DOWNLOADS,
      arrayOf("id", "system_download_id", "file_name", "url", "mime_type", "size_bytes", "status", "created_at"),
      null,
      null,
      null,
      null,
      "created_at DESC",
    ).use { cursor ->
      while (cursor.moveToNext()) {
        items.add(
          DownloadItem(
            id = cursor.getLong(0),
            systemDownloadId = cursor.getLong(1),
            fileName = cursor.getString(2),
            url = cursor.getString(3),
            mimeType = cursor.getString(4),
            sizeBytes = cursor.getLong(5),
            status = cursor.getString(6),
            createdAt = cursor.getLong(7),
          ),
        )
      }
    }
    return items
  }

  companion object {
    const val STATUS_IN_PROGRESS = "In progress"
    const val STATUS_COMPLETED = "Completed"
    const val STATUS_FAILED = "Failed"
  }
}
