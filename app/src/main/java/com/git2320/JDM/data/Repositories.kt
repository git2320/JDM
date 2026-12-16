package com.git2320.JDM.data

import com.git2320.JDM.JdmApp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

object DownloadsRepo {
    private val _items = MutableStateFlow<List<DownloadItem>>(emptyList())
    val items = _items.asStateFlow()

    fun refresh() {
        _items.value = JdmApp.db.getDownloads()
    }

    fun insert(item: DownloadItem): DownloadItem {
        val id = JdmApp.db.insertDownload(item)
        refresh()
        return item.copy(id = id)
    }

    fun update(item: DownloadItem) {
        JdmApp.db.updateDownload(item)
        refresh()
    }

    fun delete(id: Long) {
        JdmApp.db.deleteDownload(id)
        refresh()
    }

    fun clearAll() {
        JdmApp.db.clearDownloads()
        refresh()
    }

    fun get(id: Long): DownloadItem? = JdmApp.db.getDownload(id)
}

object BookmarksRepo {
    private val _items = MutableStateFlow<List<Bookmark>>(emptyList())
    val items = _items.asStateFlow()

    fun refresh() {
        _items.value = JdmApp.db.getBookmarks()
    }

    fun add(title: String, url: String) {
        JdmApp.db.addBookmark(title, url)
        refresh()
    }

    fun remove(id: Long) {
        JdmApp.db.deleteBookmark(id)
        refresh()
    }

    fun clear() {
        JdmApp.db.clearBookmarks()
        refresh()
    }
}

object HistoryRepo {
    private val _items = MutableStateFlow<List<HistoryEntry>>(emptyList())
    val items = _items.asStateFlow()

    fun refresh() {
        _items.value = JdmApp.db.getHistory()
    }

    fun add(title: String, url: String) {
        JdmApp.db.addHistory(title, url)
        refresh()
    }

    fun remove(id: Long) {
        JdmApp.db.deleteHistory(id)
        refresh()
    }

    fun clear() {
        JdmApp.db.clearHistory()
        refresh()
    }
}
