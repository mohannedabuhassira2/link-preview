package com.mohannedabuhassira.metascraperlite.fields

import com.mohannedabuhassira.metascraperlite.clean.TextCleaner
import com.mohannedabuhassira.metascraperlite.testing.page
import com.mohannedabuhassira.metascraperlite.testing.passValuesThrough
import io.mockk.MockKAnnotations
import io.mockk.every
import io.mockk.impl.annotations.MockK
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DescriptionRulesTest {
    @MockK
    private lateinit var textCleaner: TextCleaner

    private lateinit var sut: DescriptionRules

    @BeforeEach
    fun setUp() {
        MockKAnnotations.init(this)
        textCleaner.passValuesThrough()
        sut = DescriptionRules(textCleaner)
    }

    @Test
    fun `og description wins over twitter and meta descriptions`() {
        // given
        val page = page {
            meta("description", "Meta description")
            meta("twitter:description", "Twitter description")
            property("og:description", "OG description")
        }

        // when
        val description = sut.description(page)

        // then
        assertEquals("OG description", description)
    }

    @Test
    fun `falls back to the meta description, then itemprop, then JSON-LD`() {
        // given
        val pages = listOf(
            "Meta" to page { meta("description", "Meta") },
            "Item" to page { itemProp("description", "Item") },
            "From JSON-LD" to page { jsonLd("""{"description": "From JSON-LD"}""") },
        )

        // when
        val descriptions = pages.map { (_, page) -> sut.description(page) }

        // then
        assertEquals(pages.map { (expected, _) -> expected }, descriptions)
    }

    @Test
    fun `reads a description from a JSON-LD graph`() {
        // given
        val page = page {
            jsonLd("""{"@context": "https://schema.org", "@graph": [{"@type": "NewsArticle", "description": "From the graph"}]}""")
        }

        // when
        val description = sut.description(page)

        // then
        assertEquals("From the graph", description)
    }

    @Test
    fun `a description the cleaner rejects hands over to the next one`() {
        // given
        every { textCleaner.description("Rejected") } returns null
        val page = page {
            property("og:description", "Rejected")
            meta("description", "Meta description")
        }

        // when
        val description = sut.description(page)

        // then
        assertEquals("Meta description", description)
    }

    @Test
    fun `a page without a description has none`() {
        // given
        val page = page { title("Only a title") }

        // when
        val description = sut.description(page)

        // then
        assertNull(description)
    }
}
