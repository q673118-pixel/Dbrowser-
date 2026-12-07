package com.dbrowser.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class SavedPage(val title: String, val url: String)
data class HistoryEntry(val title: String, val url: String, val visitedAt: Long)

class BrowserStorage(context: Context) {
    private val prefs = context.getSharedPreferences("dbrowser_local_data", Context.MODE_PRIVATE)

    fun loadBookmarks(): List<SavedPage> = readPages("bookmarks").asList().map { item ->
        SavedPage(item.optString("title"), item.optString("url"))
    }

    fun saveBookmark(page: SavedPage) {
        val pages = readPages("bookmarks")
        if ((0 until pages.length()).none { pages.optJSONObject(it)?.optString("url") == page.url }) {
            pages.put(JSONObject().put("title", page.title).put("url", page.url))
            prefs.edit().putString("bookmarks", pages.toString()).apply()
        }
    }

    fun removeBookmark(url: String) {
        val next = JSONArray()
        readPages("bookmarks").asList().forEach { if (it.optString("url") != url) next.put(it) }
        prefs.edit().putString("bookmarks", next.toString()).apply()
    }

    fun loadHistory(): List<HistoryEntry> = readPages("history").asList().map { item ->
        HistoryEntry(item.optString("title"), item.optString("url"), item.optLong("visitedAt"))
    }

    fun recordVisit(title: String, url: String) {
        if (!url.startsWith("https://") && !url.startsWith("http://")) return
        val next = JSONArray()
        next.put(JSONObject().put("title", title).put("url", url).put("visitedAt", System.currentTimeMillis()))
        readPages("history").asList().forEach { old ->
            if (old.optString("url") != url && next.length() < 499) next.put(old)
        }
        prefs.edit().putString("history", next.toString()).apply()
    }

    fun loadOpenTabs(): List<SavedPage> = readPages("open_tabs").asList().map { item ->
        SavedPage(item.optString("title"), item.optString("url"))
    }

    fun saveOpenTabs(tabs: List<SavedPage>) {
        val next = JSONArray()
        tabs.asSequence()
            .filter { it.url.startsWith("https://") || it.url.startsWith("http://") }
            .take(20)
            .forEach { page ->
                next.put(JSONObject().put("title", page.title).put("url", page.url))
            }
        prefs.edit().putString("open_tabs", next.toString()).apply()
    }

    fun loadUiStyle(): String = prefs.getString("ui_style", "material_you") ?: "material_you"

    fun saveUiStyle(style: String) {
        prefs.edit().putString("ui_style", style).apply()
    }

    fun loadThemeMode(): String = prefs.getString("theme_mode", "system") ?: "system"

    fun saveThemeMode(mode: String) {
        prefs.edit().putString("theme_mode", mode).apply()
    }

    fun loadActiveTabUrl(): String = prefs.getString("active_tab_url", "") ?: ""

    fun saveActiveTabUrl(url: String) {
        prefs.edit().putString("active_tab_url", url).apply()
    }

    fun loadSearchEngine(): String = prefs.getString("search_engine", "https://www.google.com/search?q=")
        ?: "https://www.google.com/search?q="

    fun saveSearchEngine(template: String) {
        prefs.edit().putString("search_engine", template).apply()
    }

    fun sitePermissionDecision(origin: String, resource: String): Boolean? {
        val data = try { JSONObject(prefs.getString("site_permissions", "{}")) } catch (_: Exception) { JSONObject() }
        val key = "$origin|$resource"
        return if (data.has(key)) data.optBoolean(key) else null
    }

    fun saveSitePermissionDecision(origin: String, resource: String, allowed: Boolean) {
        val data = try { JSONObject(prefs.getString("site_permissions", "{}")) } catch (_: Exception) { JSONObject() }
        data.put("$origin|$resource", allowed)
        prefs.edit().putString("site_permissions", data.toString()).apply()
    }

    fun clearHistory() {
        prefs.edit().remove("history").apply()
    }

    private fun JSONArray.asList(): List<JSONObject> =
        (0 until length()).mapNotNull { optJSONObject(it) }

    private fun readPages(key: String): JSONArray = try {
        JSONArray(prefs.getString(key, "[]"))
    } catch (_: Exception) {
        JSONArray()
    }
}
