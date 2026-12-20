package com.mohannedabuhassira.metascraperlite.fields

import com.mohannedabuhassira.metascraperlite.clean.TextCleaner
import com.mohannedabuhassira.metascraperlite.testing.page
import com.mohannedabuhassira.metascraperlite.testing.passValuesThrough
import io.mockk.MockKAnnotations
import io.mockk.every
import io.mockk.impl.annotations.MockK
import io.mockk.verify
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TitleRulesTest {
    @MockK
    private lateinit var textCleaner: TextCleaner

    private lateinit var sut: TitleRules

    @BeforeEach
    fun setUp() {
        MockKAnnotations.init(this)
        textCleaner.passValuesThrough()
        sut = TitleRules(textCleaner)
    }

    @Test
    fun `og title wins over twitter title and the document title`() {
        // given
        val page = page {
            title("Document title")
            meta("twitter:title", "Twitter title")
            property("og:title", "OG title")
        }

        // when
        val title = sut.title(page)

        // then
        assertEquals("OG title", title)
        verify(exactly = 0) { textCleaner.title("Twitter title") }
    }

    @Test
    fun `a title the cleaner rejects hands over to the next one`() {
        // given
        every { textCleaner.title("   ") } returns null
        val page = page {
            property("og:title", "   ")
            meta("twitter:title", "Twitter title")
        }

        // when
        val title = sut.title(page)

        // then
        assertEquals("Twitter title", title)
    }

    @Test
    fun `falls back to the document title, then the JSON-LD headline`() {
        // given
        val pages = listOf(
            "Document title" to page { title("Document title") },
            "Headline" to page { jsonLd("""{"headline": "Headline"}""") },
        )

        // when
        val titles = pages.map { (_, page) -> sut.title(page) }

        // then
        assertEquals(pages.map { (expected, _) -> expected }, titles)
    }

    @Test
    fun `a page without a title has none`() {
        // given
        val page = page()

        // when
        val title = sut.title(page)

        // then
        assertNull(title)
        verify(exactly = 0) { textCleaner.title(any()) }
    }
}
