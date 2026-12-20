package com.mohannedabuhassira.metascraperlite.fields

import com.mohannedabuhassira.metascraperlite.clean.UrlCleaner
import com.mohannedabuhassira.metascraperlite.testing.PAGE_URL
import com.mohannedabuhassira.metascraperlite.testing.page
import com.mohannedabuhassira.metascraperlite.testing.passValuesThrough
import io.mockk.MockKAnnotations
import io.mockk.every
import io.mockk.impl.annotations.MockK
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class UrlRulesTest {
    @MockK
    private lateinit var urlCleaner: UrlCleaner

    private lateinit var sut: UrlRules

    @BeforeEach
    fun setUp() {
        MockKAnnotations.init(this)
        urlCleaner.passValuesThrough()
        sut = UrlRules(urlCleaner)
    }

    @Test
    fun `og url wins over the canonical link`() {
        // given
        val page = page {
            property("og:url", "https://example.com/a")
            link("canonical", "https://example.com/b")
        }

        // when
        val url = sut.url(page)

        // then
        assertEquals("https://example.com/a", url)
    }

    @Test
    fun `falls back to the canonical link`() {
        // given
        val page = page { link("canonical", "https://example.com/b") }

        // when
        val url = sut.url(page)

        // then
        assertEquals("https://example.com/b", url)
    }

    @Test
    fun `a url the cleaner rejects hands over to the next one`() {
        // given
        every { urlCleaner.clean("javascript:void(0)", any()) } returns null
        val page = page {
            property("og:url", "javascript:void(0)")
            link("canonical", "https://example.com/b")
        }

        // when
        val url = sut.url(page)

        // then
        assertEquals("https://example.com/b", url)
    }

    @Test
    fun `without url tags the page's own url is used`() {
        // given
        val page = page()

        // when
        val url = sut.url(page)

        // then
        assertEquals(PAGE_URL, url)
    }
}
