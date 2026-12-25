package com.mohannedabuhassira.linkpreview.clean.url

import com.mohannedabuhassira.linkpreview.testing.PAGE_URL
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class UrlCleanerTest {
    private lateinit var sut: UrlCleaner

    private val pageUrl = PAGE_URL.toHttpUrl()

    @BeforeEach
    fun setUp() {
        sut = UrlCleaner()
    }

    @Test
    fun `resolves relative urls against the page`() {
        // given
        val expected = mapOf(
            "/images/a.jpg" to "https://example.com/images/a.jpg",
            "b.jpg" to "https://example.com/b.jpg",
            "//cdn.example.com/c.jpg" to "https://cdn.example.com/c.jpg",
            "../d.jpg" to "https://example.com/d.jpg",
        )

        // when
        val cleaned = expected.keys.associateWith { sut.clean(it, pageUrl)?.toString() }

        // then
        assertEquals(expected, cleaned)
    }

    @Test
    fun `keeps absolute urls as they are`() {
        // given
        val urls = listOf(
            "https://other.com/a?id=1#top",
            "http://other.com/",
            "https://www.other.com/a/b/",
        )

        // when
        val cleaned = urls.map { sut.clean(it, pageUrl)?.toString() }

        // then
        assertEquals(urls, cleaned)
    }

    @Test
    fun `trims the whitespace around a url`() {
        // given
        val url = "  https://other.com/a\n"

        // when
        val cleaned = sut.clean(url, pageUrl)?.toString()

        // then
        assertEquals("https://other.com/a", cleaned)
    }

    @Test
    fun `removes credentials`() {
        // given
        val urls = listOf(
            "https://alice:secret@other.com/a.jpg",
            "https://alice@other.com/a.jpg",
        )

        // when
        val cleaned = urls.map { sut.clean(it, pageUrl)?.toString() }

        // then
        assertEquals(listOf("https://other.com/a.jpg", "https://other.com/a.jpg"), cleaned)
    }

    @Test
    fun `removes utm tracking parameters and keeps the rest`() {
        // given
        val expected = mapOf(
            "https://other.com/a?utm_source=x&id=1&UTM_Medium=y" to "https://other.com/a?id=1",
            "https://other.com/a?utm_source=x" to "https://other.com/a",
            "https://other.com/a?utm=1" to "https://other.com/a?utm=1",
        )

        // when
        val cleaned = expected.keys.associateWith { sut.clean(it, pageUrl)?.toString() }

        // then
        assertEquals(expected, cleaned)
    }

    @Test
    fun `removes text fragments and keeps the anchor before them`() {
        // given
        val expected = mapOf(
            "https://other.com/a#:~:text=hello" to "https://other.com/a",
            "https://other.com/a#top:~:text=hello" to "https://other.com/a#top",
        )

        // when
        val cleaned = expected.keys.associateWith { sut.clean(it, pageUrl)?.toString() }

        // then
        assertEquals(expected, cleaned)
    }

    @Test
    fun `rejects values that are not web urls`() {
        // given
        val values = listOf(
            null,
            "",
            "   ",
            "undefined",
            " null ",
            "javascript:alert(1)",
            "mailto:someone@example.com",
            "data:image/png;base64,iVBORw0KGgo=",
            "http://",
        )

        // when
        val cleaned = values.associateWith { sut.clean(it, pageUrl)?.toString() }

        // then
        assertEquals(values.associateWith { null }, cleaned)
    }
}
