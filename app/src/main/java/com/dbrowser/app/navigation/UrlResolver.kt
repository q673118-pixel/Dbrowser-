package com.dbrowser.app.navigation

import java.util.Locale

object UrlResolver {
    private val domainPattern = Regex(
        "^(?=.{1,253}$)(?:[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?\\.)+[a-zA-Z]{2,63}(?::\\d{1,5})?(?:[/?#].*)?$"
    )

    const val GOOGLE = "https://www.google.com/search?q="
    const val BING = "https://www.bing.com/search?q="
    const val DUCKDUCKGO = "https://duckduckgo.com/?q="

    fun resolve(input: String, searchEngine: String = GOOGLE): String {
        val value = input.trim()
        if (value.isEmpty()) return "about:blank"
        if (value.equals("about:blank", ignoreCase = true)) return "about:blank"

        val lower = value.lowercase(Locale.ROOT)
        if (lower.startsWith("https://") || lower.startsWith("http://")) return value
        if (lower.startsWith("about:")) return value
        if (lower.startsWith("file:") || lower.startsWith("javascript:") ||
            lower.startsWith("intent:") || lower.startsWith("data:")) {
            return searchEngine + encodeQuery(value)
        }

        val firstToken = value.substringBefore(' ')
        val looksLikeHost = domainPattern.matches(firstToken) ||
            firstToken.startsWith("localhost") ||
            firstToken.matches(Regex("^\\d{1,3}(\\.\\d{1,3}){3}(:\\d+)?$"))

        return if (looksLikeHost && !value.contains(' ')) "https://$value"
        else searchEngine + encodeQuery(value)
    }

    private fun encodeQuery(value: String): String =
        java.net.URLEncoder.encode(value, Charsets.UTF_8.name())
}
