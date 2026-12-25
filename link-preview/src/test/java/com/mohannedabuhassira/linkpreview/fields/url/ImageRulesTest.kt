package com.mohannedabuhassira.linkpreview.fields.url

import com.mohannedabuhassira.linkpreview.clean.url.ImageUrlCleaner
import com.mohannedabuhassira.linkpreview.testing.page
import com.mohannedabuhassira.linkpreview.testing.passValuesThrough
import io.mockk.MockKAnnotations
import io.mockk.every
import io.mockk.impl.annotations.MockK
import io.mockk.verify
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ImageRulesTest {
    @MockK
    private lateinit var imageUrlCleaner: ImageUrlCleaner

    private lateinit var sut: ImageRules

    @BeforeEach
    fun setUp() {
        MockKAnnotations.init(this)
        imageUrlCleaner.passValuesThrough()
        sut = ImageRules(imageUrlCleaner)
    }

    @Test
    fun `og image wins over twitter image`() {
        // given
        val page = page {
            meta("twitter:image", "/twitter.jpg")
            property("og:image", "/og.jpg")
        }

        // when
        val image = sut.imageUrl(page)

        // then
        assertEquals("/og.jpg", image)
    }

    @Test
    fun `the secure og image url wins over og image`() {
        // given
        val page = page {
            property("og:image", "http://example.com/plain.jpg")
            property("og:image:secure_url", "https://example.com/secure.jpg")
        }

        // when
        val image = sut.imageUrl(page)

        // then
        assertEquals("https://example.com/secure.jpg", image)
    }

    @Test
    fun `an image the cleaner rejects hands over to the next one`() {
        // given
        every { imageUrlCleaner.clean("https://example.com/clip.mp4", any()) } returns null
        val page = page {
            property("og:image", "https://example.com/clip.mp4")
            meta("twitter:image", "https://example.com/poster.jpg")
        }

        // when
        val image = sut.imageUrl(page)

        // then
        assertEquals("https://example.com/poster.jpg", image)
    }

    @Test
    fun `falls back to the JSON-LD image`() {
        // given
        val page = page { jsonLd("""{"@type": "NewsArticle", "image": {"url": "https://cdn.example.com/a.jpg"}}""") }

        // when
        val image = sut.imageUrl(page)

        // then
        assertEquals("https://cdn.example.com/a.jpg", image)
    }

    @Test
    fun `a page without an image has none`() {
        // given
        val page = page { title("Only a title") }

        // when
        val image = sut.imageUrl(page)

        // then
        assertNull(image)
        verify(exactly = 0) { imageUrlCleaner.clean(any(), any()) }
    }
}
