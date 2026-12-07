package com.dbrowser.app.privacy

import android.webkit.WebView
import androidx.webkit.ProfileStore
import androidx.webkit.WebStorageCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature

/**
 * Owns the temporary WebView profile used by private tabs.
 *
 * Private browsing is enabled only when the installed System WebView supports
 * both profile separation and complete browsing-data deletion.
 */
object PrivateBrowsing {
    const val PROFILE_NAME = "dbrowser_private"

    fun isSupported(): Boolean =
        WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE) &&
            WebViewFeature.isFeatureSupported(WebViewFeature.DELETE_BROWSING_DATA)

    fun attach(webView: WebView): Boolean {
        if (!isSupported()) return false
        WebViewCompat.setProfile(webView, PROFILE_NAME)
        return true
    }

    fun clearSession(onComplete: () -> Unit) {
        if (!isSupported()) {
            onComplete()
            return
        }

        val profile = ProfileStore.getInstance().getOrCreateProfile(PROFILE_NAME)
        WebStorageCompat.deleteBrowsingData(profile.webStorage, Runnable {
            onComplete()
        })
    }
}
