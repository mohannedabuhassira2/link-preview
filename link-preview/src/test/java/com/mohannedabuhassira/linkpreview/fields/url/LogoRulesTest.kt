package com.mohannedabuhassira.linkpreview.fields.url

import com.mohannedabuhassira.linkpreview.clean.url.ImageUrlCleaner
import com.mohannedabuhassira.linkpreview.testing.page
import com.mohannedabuhassira.linkpreview.testing.passValuesThrough
import io.mockk.MockKAnnotations
import io.mockk.impl.annotations.MockK
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LogoRulesTest {
    @MockK
    private lateinit var imageUrlCleaner: ImageUrlCleaner

    private lateinit var sut: LogoRules

    @BeforeEach
    fun setUp() {
        MockKAnnotations.init(this)
        imageUrlCleaner.passValuesThrough()
        sut = LogoRules(imageUrlCleaner)
    }

    @Test
    fun `reads the og logo`() {
        // given
        val page = page { property("og:logo", "/logo.png") }

        // when
        val logo = sut.logoUrl(page)

        // then
        assertEquals("/logo.png", logo)
    }

    @Test
    fun `reads a square JSON-LD logo`() {
        // given
        val page = page {
            jsonLd("""{"publisher": {"logo": {"url": "https://cdn.example.com/l.png", "width": 60, "height": 60}}}""")
        }

        // when
        val logo = sut.logoUrl(page)

        // then
        assertEquals("https://cdn.example.com/l.png", logo)
    }

    @Test
    fun `skips a JSON-LD logo that isn't square`() {
        // given
        val page = page {
            jsonLd("""{"publisher": {"logo": {"url": "https://cdn.example.com/l.png", "width": 600, "height": 60}}}""")
        }

        // when
        val logo = sut.logoUrl(page)

        // then
        assertNull(logo)
    }

    @Test
    fun `falls back to the touch icon, then the favicon`() {
        // given
        val pages = listOf(
            "/apple-touch-icon.png" to page {
                link("icon", "/favicon.ico")
                link("apple-touch-icon", "/apple-touch-icon.png")
            },
            "/favicon.ico" to page { link("icon", "/favicon.ico") },
            "/old-favicon.ico" to page { link("shortcut icon", "/old-favicon.ico") },
        )

        // when
        val logos = pages.map { (_, page) -> sut.logoUrl(page) }

        // then
        assertEquals(pages.map { (expected, _) -> expected }, logos)
    }

    @Test
    fun `a declared logo wins over the icons`() {
        // given
        val page = page {
            link("apple-touch-icon", "/apple-touch-icon.png")
            property("og:logo", "/logo.png")
        }

        // when
        val logo = sut.logoUrl(page)

        // then
        assertEquals("/logo.png", logo)
    }

    @Test
    fun `a JSON-LD logo is square whether its sizes are written as numbers or text`() {
        // given
        val page = page {
            jsonLd("""{"publisher": {"logo": {"url": "https://cdn.example.com/l.png", "width": "512", "height": 512}}}""")
        }

        // when
        val logo = sut.logoUrl(page)

        // then
        assertEquals("https://cdn.example.com/l.png", logo)
    }

    @Test
    fun `the biggest icon is picked by its sizes`() {
        // given
        val page = page {
            link("icon", "/favicon-16.png", sizes = "16x16")
            link("icon", "/favicon-192.png", sizes = "192x192")
            link("icon", "/favicon-32.png", sizes = "32x32")
        }

        // when
        val logo = sut.logoUrl(page)

        // then
        assertEquals("/favicon-192.png", logo)
    }
}
