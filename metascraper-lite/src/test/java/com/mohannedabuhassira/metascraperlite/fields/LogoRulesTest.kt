package com.mohannedabuhassira.metascraperlite.fields

import com.mohannedabuhassira.metascraperlite.clean.ImageUrlCleaner
import com.mohannedabuhassira.metascraperlite.testing.page
import com.mohannedabuhassira.metascraperlite.testing.passValuesThrough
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
        val logo = sut.logo(page)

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
        val logo = sut.logo(page)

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
        val logo = sut.logo(page)

        // then
        assertNull(logo)
    }
}
