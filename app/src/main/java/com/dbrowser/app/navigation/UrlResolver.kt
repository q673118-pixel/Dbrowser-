package com.dbrowser.app.navigation

import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale

object UrlResolver {
    const val GOOGLE = "https://www.google.com/search?q="
    const val BING = "https://www.bing.com/search?q="
    const val DUCKDUCKGO = "https://duckduckgo.com/?q="

    private val domainPattern = Regex(
        "^(?=.{1,253}$)(?:[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?\\.)+[a-zA-Z]{2,63}(?::\\d{1,5})?(?:[/?#].*)?$"
    )
    private val localhostPattern = Regex("^localhost(?::\\d{1,5})?(?:[/?#].*)?$")
    private val ipv4Pattern = Regex("^\\d{1,3}(\\.\\d{1,3}){3}(?::\\d{1,5})?(?:[/?#].*)?$")

    fun resolve(input: String, searchEngine: String = GOOGLE): String {
        val value = input.trim()
        if (value.isEmpty()) return "about:blank"
        if (value.equals("about:blank", ignoreCase = true)) return "about:blank"

        val lower = value.lowercase(Locale.ROOT)
        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            return if (isValidWebUrl(value)) value else search(searchEngine, value)
        }

        val looksLikeAddress = domainPattern.matches(value) || localhostPattern.matches(value) ||
            (ipv4Pattern.matches(value) && isValidIpv4(
                value.substringBefore(':').substringBefore('/').substringBefore('?').substringBefore('#')
            ))
        if (looksLikeAddress) {
            val candidate = "https://$value"
            if (isValidWebUrl(candidate)) return candidate
        }

        return search(searchEngine, value)
    }

    private fun isValidWebUrl(value: String): Boolean = try {
        val uri = URI(value)
        val scheme = uri.scheme?.lowercase(Locale.ROOT)
        scheme in setOf("http", "https") &&
            !uri.host.isNullOrBlank() &&
            uri.userInfo == null &&
            uri.port in -1..65535
    } catch (_: Exception) {
        false
    }

    private fun isValidIpv4(host: String): Boolean {
        val octets = host.split('.')
        return octets.size == 4 && octets.all { part ->
            val value = part.toIntOrNull()
            value != null && value in 0..255
        }
    }

    private fun search(template: String, query: String): String {
        val safeTemplate = if (template in setOf(GOOGLE, BING, DUCKDUCKGO)) template else GOOGLE
        return safeTemplate + URLEncoder.encode(query, StandardCharsets.UTF_8.name())
    }
}
