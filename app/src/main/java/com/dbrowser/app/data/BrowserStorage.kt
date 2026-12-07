package com.dbrowser.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class SavedPage(val title: String, val url: String)
data class HistoryEntry(val title: String, val url: String, val visitedAt: Long)

class BrowserStorage(context: Context) {
    private val prefs = context.getSharedPreferences("dbrowser_local_data", Context.MODE_PRIVATE)

    fun loadBookmarks(): List<SavedPage> = readPages("bookmarks").map {
        SavedPage(it.optString("title"), it.optString("url"))
    }

    fun saveBookmark(page: SavedPage) {
        val pages = readPages("bookmarks")
        if (pages.none { it.optString("url") == page.url }) {
            pages.put(JSONObject().put("title", page.title).put("url", page.url))
            prefs.edit().putString("bookmarks", pages.toString()).apply()
        }
    }

    fun removeBookmark(url: String) {
        val next = JSONArray()
        readPages("bookmarks").forEach { if (it.optString("url") != url) next.put(it) }
        prefs.edit().putString("bookmarks", next.toString()).apply()
    }

    fun loadHistory(): List<HistoryEntry> = readPages("history").map {
        HistoryEntry(it.optString("title"), it.optString("url"), it.optLong("visitedAt"))
    }

    fun recordVisit(title: String, url: String) {
        if (!url.startsWith("https://") && !url.startsWith("http://")) return
        val next = JSONArray()
        next.put(JSONObject().put("title", title).put("url", url).put("visitedAt", System.currentTimeMillis()))
        readPages("history").forEach { old ->
            if (old.optString("url") != url && next.length() < 499) next.put(old)
        }
        prefs.edit().putString("history", next.toString()).apply()
    }

    fun clearHistory() {
        prefs.edit().remove("history").apply()
    }

    private fun readPages(key: String): JSONArray = try {
        JSONArray(prefs.getString(key, "[]"))
    } catch (_: Exception) {
        JSONArray()
    }
}
