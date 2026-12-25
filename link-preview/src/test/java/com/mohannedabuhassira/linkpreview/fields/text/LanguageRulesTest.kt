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

class LanguageRulesTest {
    @MockK
    private lateinit var textCleaner: TextCleaner

    private lateinit var sut: LanguageRules

    @BeforeEach
    fun setUp() {
        MockKAnnotations.init(this)
        textCleaner.passValuesThrough()
        sut = LanguageRules(textCleaner)
    }

    @Test
    fun `the og locale wins over itemprop and the html lang`() {
        // given
        val page = page(lang = "fr-CA") {
            property("og:locale", "en_US")
            itemProp("inLanguage", "heb")
        }

        // when
        val language = sut.language(page)

        // then
        assertEquals("en_US", language)
    }

    @Test
    fun `falls back to itemprop, then the html lang`() {
        // given
        val pages = listOf(
            "heb" to page(lang = "fr-CA") { itemProp("inLanguage", "heb") },
            "fr-CA" to page(lang = "fr-CA"),
        )

        // when
        val languages = pages.map { (_, page) -> sut.language(page) }

        // then
        assertEquals(pages.map { (expected, _) -> expected }, languages)
    }

    @Test
    fun `a language the cleaner doesn't know hands over to the next one`() {
        // given
        every { textCleaner.language("xx_XX") } returns null
        val page = page(lang = "fr") { property("og:locale", "xx_XX") }

        // when
        val language = sut.language(page)

        // then
        assertEquals("fr", language)
    }
}
