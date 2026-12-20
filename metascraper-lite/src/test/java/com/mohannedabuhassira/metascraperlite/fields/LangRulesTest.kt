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

class LangRulesTest {
    @MockK
    private lateinit var textCleaner: TextCleaner

    private lateinit var sut: LangRules

    @BeforeEach
    fun setUp() {
        MockKAnnotations.init(this)
        textCleaner.passValuesThrough()
        sut = LangRules(textCleaner)
    }

    @Test
    fun `the og locale wins over itemprop and the html lang`() {
        // given
        val page = page(lang = "fr-CA") {
            property("og:locale", "en_US")
            itemProp("inLanguage", "heb")
        }

        // when
        val lang = sut.lang(page)

        // then
        assertEquals("en_US", lang)
    }

    @Test
    fun `falls back to itemprop, then the html lang`() {
        // given
        val pages = listOf(
            "heb" to page(lang = "fr-CA") { itemProp("inLanguage", "heb") },
            "fr-CA" to page(lang = "fr-CA"),
        )

        // when
        val langs = pages.map { (_, page) -> sut.lang(page) }

        // then
        assertEquals(pages.map { (expected, _) -> expected }, langs)
    }

    @Test
    fun `a language the cleaner doesn't know hands over to the next one`() {
        // given
        every { textCleaner.lang("xx_XX") } returns null
        val page = page(lang = "fr") { property("og:locale", "xx_XX") }

        // when
        val lang = sut.lang(page)

        // then
        assertEquals("fr", lang)
    }
}
