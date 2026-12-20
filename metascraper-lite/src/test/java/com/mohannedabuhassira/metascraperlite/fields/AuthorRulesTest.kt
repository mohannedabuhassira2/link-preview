package com.mohannedabuhassira.metascraperlite.fields

import com.mohannedabuhassira.metascraperlite.clean.DateCleaner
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

class AuthorRulesTest {
    @MockK
    private lateinit var textCleaner: TextCleaner

    @MockK
    private lateinit var dateCleaner: DateCleaner

    private lateinit var sut: AuthorRules

    @BeforeEach
    fun setUp() {
        MockKAnnotations.init(this)
        textCleaner.passValuesThrough()
        // Reads no text as a date, so bylines are kept.
        every { dateCleaner.date(any()) } returns null
        sut = AuthorRules(textCleaner, dateCleaner)
    }

    @Test
    fun `JSON-LD authors win and several are joined`() {
        // given
        val page = page {
            meta("author", "Someone Else")
            jsonLd("""{"@type": "NewsArticle", "author": [{"name": "Ada Lovelace"}, {"name": "Alan Turing"}]}""")
        }

        // when
        val author = sut.author(page)

        // then
        assertEquals("Ada Lovelace and Alan Turing", author)
    }

    @Test
    fun `falls back to the meta author, then the twitter creator`() {
        // given
        val pages = listOf(
            "Jane Doe" to page { meta("author", "Jane Doe") },
            "@verge" to page { meta("twitter:creator", "@verge") },
        )

        // when
        val authors = pages.map { (_, page) -> sut.author(page) }

        // then
        assertEquals(pages.map { (expected, _) -> expected }, authors)
    }

    @Test
    fun `an author the cleaner rejects hands over to the next one`() {
        // given
        every { textCleaner.author("https://example.com/jane") } returns null
        val page = page {
            meta("author", "https://example.com/jane")
            meta("twitter:creator", "@jane")
        }

        // when
        val author = sut.author(page)

        // then
        assertEquals("@jane", author)
    }

    @Test
    fun `a byline that is a date is skipped`() {
        // given
        every { dateCleaner.date("December 8, 2026") } returns "2026-12-08T00:00:00.000Z"
        val page = page {
            raw("""<span class="byline">December 8, 2026</span>""")
            raw("""<span class="byline">Jane Doe</span>""")
        }

        // when
        val author = sut.author(page)

        // then
        assertEquals("Jane Doe", author)
    }

    @Test
    fun `a byline of one word is not an author`() {
        // given
        val page = page { raw("""<span class="byline">Staff</span>""") }

        // when
        val author = sut.author(page)

        // then
        assertNull(author)
    }
}
