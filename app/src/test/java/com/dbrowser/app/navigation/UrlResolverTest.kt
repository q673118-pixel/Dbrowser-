package com.dbrowser.app.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class UrlResolverTest {
    @Test fun addsHttpsToDomain() {
        assertEquals("https://example.com", UrlResolver.resolve("example.com"))
    }

    @Test fun preservesExplicitHttpScheme() {
        assertEquals("http://example.com/path", UrlResolver.resolve("http://example.com/path"))
    }

    @Test fun searchesPlainText() {
        assertEquals(
            "https://www.google.com/search?q=hello+world",
            UrlResolver.resolve("hello world")
        )
    }

    @Test fun rejectsExecutableSchemesAsSearchText() {
        assertEquals(
            "https://www.google.com/search?q=javascript%3Aalert%281%29",
            UrlResolver.resolve("javascript:alert(1)")
        )
    }

    @Test fun supportsCustomSearchEngineTemplate() {
        assertEquals(
            "https://duckduckgo.com/?q=hello+browser",
            UrlResolver.resolve("hello browser", "https://duckduckgo.com/?q=")
        )
    }

    @Test fun addsHttpsToLocalhost() {
        assertEquals("https://localhost:8080", UrlResolver.resolve("localhost:8080"))
    }

    @Test fun rejectsIntentAndDataSchemesAsSearchText() {
        assertEquals(
            "https://www.google.com/search?q=intent%3A%23Intent%3B",
            UrlResolver.resolve("intent:#Intent;")
        )
        assertEquals(
            "https://www.google.com/search?q=data%3Atext%2Fhtml%2Ctest",
            UrlResolver.resolve("data:text/html,test")
        )
    }

    @Test fun rejectsMalformedWebUrlsAsSearchText() {
        assertEquals(
            "https://www.google.com/search?q=https%3A%2F%2Fexample.com%3Ainvalid",
            UrlResolver.resolve("https://example.com:invalid")
        )
    }

    @Test fun rejectsOutOfRangeIpv4Address() {
        assertEquals(
            "https://www.google.com/search?q=999.999.999.999",
            UrlResolver.resolve("999.999.999.999")
        )
    }

    @Test fun onlyAllowsAboutBlank() {
        assertEquals(
            "https://www.google.com/search?q=about%3Aconfig",
            UrlResolver.resolve("about:config")
        )
    }

    @Test fun emptyInputIsBlank() {
        assertEquals("about:blank", UrlResolver.resolve("  "))
    }
}
