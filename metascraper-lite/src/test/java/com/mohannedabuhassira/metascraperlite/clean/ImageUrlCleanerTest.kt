package com.mohannedabuhassira.metascraperlite.clean

import com.mohannedabuhassira.metascraperlite.testing.PAGE_URL
import com.mohannedabuhassira.metascraperlite.testing.resolveAbsoluteUrls
import io.mockk.MockKAnnotations
import io.mockk.every
import io.mockk.impl.annotations.MockK
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ImageUrlCleanerTest {
    @MockK
    private lateinit var urlCleaner: UrlCleaner

    private lateinit var sut: ImageUrlCleaner

    private val pageUrl = PAGE_URL.toHttpUrl()

    @BeforeEach
    fun setUp() {
        MockKAnnotations.init(this)
        urlCleaner.resolveAbsoluteUrls()
        sut = ImageUrlCleaner(urlCleaner)
    }

    @Test
    fun `keeps the url the url cleaner resolves`() {
        // given
        every { urlCleaner.resolve("/og.jpg", pageUrl) } returns "https://example.com/og.jpg".toHttpUrl()

        // when
        val cleaned = sut.clean("/og.jpg", pageUrl)

        // then
        assertEquals("https://example.com/og.jpg", cleaned)
    }

    @Test
    fun `skips what the url cleaner rejects`() {
        // given
        every { urlCleaner.resolve("javascript:void(0)", pageUrl) } returns null

        // when
        val cleaned = sut.clean("javascript:void(0)", pageUrl)

        // then
        assertNull(cleaned)
    }

    @Test
    fun `skips video and audio files`() {
        // given
        val urls = listOf(
            "https://example.com/clip.mp4",
            "https://example.com/clip.MOV",
            "https://example.com/clip.webm?autoplay=1",
            "https://example.com/stream.m3u8",
            "https://example.com/song.mp3",
            "https://example.com/voice.ogg",
        )

        // when
        val cleaned = urls.associateWith { sut.clean(it, pageUrl) }

        // then
        assertEquals(urls.associateWith { null }, cleaned)
    }

    @Test
    fun `keeps images that only mention a media extension elsewhere`() {
        // given
        val urls = listOf(
            "https://cdn.example.com/a.png?w=1200",
            "https://example.com/mp4/poster.jpg",
            "https://example.com/poster.jpg?source=clip.mp4",
            "https://example.com/clip.mp4.jpg",
        )

        // when
        val cleaned = urls.map { sut.clean(it, pageUrl) }

        // then
        assertEquals(urls, cleaned)
    }

    @Test
    fun `skips tracking pixels`() {
        // given
        val urls = listOf(
            "https://fls-eu.amazon.ae/1/batch/1/OP/A2VIGQ35RCS4UG:704-2050514",
            "https://t.co/1/i/adsct?bci=4&eci=3&p_id=Twitter",
            "https://www.facebook.com/tr?id=123&ev=PageView&noscript=1",
            "https://www.facebook.com/tr/?id=123&ev=PageView",
            "https://bat.bing.com/action/0?ti=123&Ver=2",
            "https://www.smyk.com/sbbi/?sbbpg=utMedia&vii=dh547ff8",
        )

        // when
        val cleaned = urls.associateWith { sut.clean(it, pageUrl) }

        // then
        assertEquals(urls.associateWith { null }, cleaned)
    }

    @Test
    fun `keeps images that only look like tracking pixels`() {
        // given
        val urls = listOf(
            "https://www.facebook.com/tr/photo.jpg",
            "https://lookaside.facebook.com/tr/",
            "https://example.com/blog/sbbi/photo.jpg",
            "https://notat.co/1/i/adsct",
            "https://example.com/?u=bat.bing.com/action/",
        )

        // when
        val cleaned = urls.map { sut.clean(it, pageUrl) }

        // then
        assertEquals(urls, cleaned)
    }
}
