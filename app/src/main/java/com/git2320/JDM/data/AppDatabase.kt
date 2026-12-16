package com.git2320.JDM.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class AppDatabase(context: Context) :
    SQLiteOpenHelper(context.applicationContext, "jdm.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE downloads (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                url TEXT NOT NULL,
                title TEXT NOT NULL,
                file_name TEXT NOT NULL,
                file_path TEXT,
                thumbnail TEXT,
                source TEXT,
                format_label TEXT NOT NULL DEFAULT '',
                ext TEXT NOT NULL DEFAULT 'mp4',
                media_type TEXT NOT NULL DEFAULT 'video',
                status TEXT NOT NULL DEFAULT 'QUEUED',
                bytes_downloaded INTEGER NOT NULL DEFAULT 0,
                total_bytes INTEGER NOT NULL DEFAULT 0,
                created_at INTEGER NOT NULL DEFAULT 0,
                completed_at INTEGER,
                error TEXT,
                audio_url TEXT,
                headers_json TEXT,
                audio_headers_json TEXT,
                audio_bytes INTEGER NOT NULL DEFAULT 0,
                audio_total INTEGER NOT NULL DEFAULT 0,
                audio_downloaded INTEGER NOT NULL DEFAULT 0,
                needs_merge INTEGER NOT NULL DEFAULT 0,
                webpage_url TEXT,
                speed_bps INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE bookmarks (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                url TEXT NOT NULL,
                created_at INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE history (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                url TEXT NOT NULL,
                visited_at INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    @Synchronized
    fun insertDownload(item: DownloadItem): Long {
        val values = downloadValues(item)
        values.remove("id")
        return writableDatabase.insert("downloads", null, values)
    }

    @Synchronized
    fun updateDownload(item: DownloadItem) {
        writableDatabase.update("downloads", downloadValues(item), "id = ?", arrayOf(item.id.toString()))
    }

    @Synchronized
    fun deleteDownload(id: Long) {
        writableDatabase.delete("downloads", "id = ?", arrayOf(id.toString()))
    }

    @Synchronized
    fun clearDownloads() {
        writableDatabase.delete("downloads", null, null)
    }

    @Synchronized
    fun getDownloads(): List<DownloadItem> {
        val list = ArrayList<DownloadItem>()
        readableDatabase.query("downloads", null, null, null, null, null, "created_at DESC").use { c ->
            while (c.moveToNext()) {
                list.add(readDownload(c))
            }
        }
        return list
    }

    @Synchronized
    fun getDownload(id: Long): DownloadItem? {
        readableDatabase.query("downloads", null, "id = ?", arrayOf(id.toString()), null, null, null).use { c ->
            if (c.moveToFirst()) return readDownload(c)
        }
        return null
    }

    @Synchronized
    fun pauseActiveDownloads() {
        val values = ContentValues().apply {
            put("status", DownloadStatus.PAUSED.name)
            put("speed_bps", 0L)
        }
        writableDatabase.update(
            "downloads",
            values,
            "status IN (?, ?, ?)",
            arrayOf(
                DownloadStatus.QUEUED.name,
                DownloadStatus.DOWNLOADING.name,
                DownloadStatus.MERGING.name
            )
        )
    }

    private fun downloadValues(item: DownloadItem): ContentValues = ContentValues().apply {
        put("id", item.id)
        put("url", item.url)
        put("title", item.title)
        put("file_name", item.fileName)
        put("file_path", item.filePath)
        put("thumbnail", item.thumbnail)
        put("source", item.source)
        put("format_label", item.formatLabel)
        put("ext", item.ext)
        put("media_type", item.mediaType)
        put("status", item.status.name)
        put("bytes_downloaded", item.bytesDownloaded)
        put("total_bytes", item.totalBytes)
        put("created_at", item.createdAt)
        put("completed_at", item.completedAt)
        put("error", item.error)
        put("audio_url", item.audioUrl)
        put("headers_json", item.headersJson)
        put("audio_headers_json", item.audioHeadersJson)
        put("audio_bytes", item.audioBytes)
        put("audio_total", item.audioTotal)
        put("audio_downloaded", item.audioDownloaded)
        put("needs_merge", if (item.needsMerge) 1 else 0)
        put("webpage_url", item.webpageUrl)
        put("speed_bps", item.speedBps)
    }

    private fun readDownload(c: Cursor): DownloadItem = DownloadItem(
        id = c.getLong(c.getColumnIndexOrThrow("id")),
        url = c.getString(c.getColumnIndexOrThrow("url")),
        title = c.getString(c.getColumnIndexOrThrow("title")),
        fileName = c.getString(c.getColumnIndexOrThrow("file_name")),
        filePath = c.getString(c.getColumnIndexOrThrow("file_path")),
        thumbnail = c.getString(c.getColumnIndexOrThrow("thumbnail")),
        source = c.getString(c.getColumnIndexOrThrow("source")),
        formatLabel = c.getString(c.getColumnIndexOrThrow("format_label")),
        ext = c.getString(c.getColumnIndexOrThrow("ext")),
        mediaType = c.getString(c.getColumnIndexOrThrow("media_type")),
        status = runCatching {
            DownloadStatus.valueOf(c.getString(c.getColumnIndexOrThrow("status")))
        }.getOrDefault(DownloadStatus.QUEUED),
        bytesDownloaded = c.getLong(c.getColumnIndexOrThrow("bytes_downloaded")),
        totalBytes = c.getLong(c.getColumnIndexOrThrow("total_bytes")),
        createdAt = c.getLong(c.getColumnIndexOrThrow("created_at")),
        completedAt = c.getLongOrNull("completed_at"),
        error = c.getString(c.getColumnIndexOrThrow("error")),
        audioUrl = c.getString(c.getColumnIndexOrThrow("audio_url")),
        headersJson = c.getString(c.getColumnIndexOrThrow("headers_json")),
        audioHeadersJson = c.getString(c.getColumnIndexOrThrow("audio_headers_json")),
        audioBytes = c.getLong(c.getColumnIndexOrThrow("audio_bytes")),
        audioTotal = c.getLong(c.getColumnIndexOrThrow("audio_total")),
        audioDownloaded = c.getLong(c.getColumnIndexOrThrow("audio_downloaded")),
        needsMerge = c.getInt(c.getColumnIndexOrThrow("needs_merge")) != 0,
        webpageUrl = c.getString(c.getColumnIndexOrThrow("webpage_url")),
        speedBps = c.getLong(c.getColumnIndexOrThrow("speed_bps"))
    )

    // Bookmarks
    @Synchronized
    fun addBookmark(title: String, url: String): Long {
        val values = ContentValues().apply {
            put("title", title)
            put("url", url)
            put("created_at", System.currentTimeMillis())
        }
        return writableDatabase.insert("bookmarks", null, values)
    }

    @Synchronized
    fun deleteBookmark(id: Long) {
        writableDatabase.delete("bookmarks", "id = ?", arrayOf(id.toString()))
    }

    @Synchronized
    fun clearBookmarks() {
        writableDatabase.delete("bookmarks", null, null)
    }

    @Synchronized
    fun getBookmarks(): List<Bookmark> {
        val list = ArrayList<Bookmark>()
        readableDatabase.query("bookmarks", null, null, null, null, null, "created_at DESC").use { c ->
            while (c.moveToNext()) {
                list.add(
                    Bookmark(
                        id = c.getLong(c.getColumnIndexOrThrow("id")),
                        title = c.getString(c.getColumnIndexOrThrow("title")),
                        url = c.getString(c.getColumnIndexOrThrow("url")),
                        createdAt = c.getLong(c.getColumnIndexOrThrow("created_at"))
                    )
                )
            }
        }
        return list
    }

    // History
    @Synchronized
    fun addHistory(title: String, url: String) {
        val values = ContentValues().apply {
            put("title", title)
            put("url", url)
            put("visited_at", System.currentTimeMillis())
        }
        writableDatabase.insert("history", null, values)
        val keep = 500
        writableDatabase.execSQL(
            "DELETE FROM history WHERE id NOT IN (SELECT id FROM history ORDER BY visited_at DESC LIMIT $keep)"
        )
    }

    @Synchronized
    fun deleteHistory(id: Long) {
        writableDatabase.delete("history", "id = ?", arrayOf(id.toString()))
    }

    @Synchronized
    fun clearHistory() {
        writableDatabase.delete("history", null, null)
    }

    @Synchronized
    fun getHistory(): List<HistoryEntry> {
        val list = ArrayList<HistoryEntry>()
        readableDatabase.query("history", null, null, null, null, null, "visited_at DESC").use { c ->
            while (c.moveToNext()) {
                list.add(
                    HistoryEntry(
                        id = c.getLong(c.getColumnIndexOrThrow("id")),
                        title = c.getString(c.getColumnIndexOrThrow("title")),
                        url = c.getString(c.getColumnIndexOrThrow("url")),
                        visitedAt = c.getLong(c.getColumnIndexOrThrow("visited_at"))
                    )
                )
            }
        }
        return list
    }

    private fun Cursor.getLongOrNull(name: String): Long? {
        val idx = getColumnIndexOrThrow(name)
        return if (isNull(idx)) null else getLong(idx)
    }
}
