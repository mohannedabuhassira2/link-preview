package com.mohannedabuhassira.linkpreview.fields.text

import com.mohannedabuhassira.linkpreview.clean.text.TextCleaner
import com.mohannedabuhassira.linkpreview.testing.page
import com.mohannedabuhassira.linkpreview.testing.passValuesThrough
import io.mockk.MockKAnnotations
import io.mockk.every
import io.mockk.impl.annotations.MockK
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class AuthorRulesTest {
    @MockK
    private lateinit var textCleaner: TextCleaner

    private lateinit var sut: AuthorRules

    @BeforeEach
    fun setUp() {
        MockKAnnotations.init(this)
        textCleaner.passValuesThrough()
        sut = AuthorRules(textCleaner)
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
}
