package com.mohannedabuhassira.linkpreview.fields

import com.mohannedabuhassira.linkpreview.clean.TextCleaner
import com.mohannedabuhassira.linkpreview.testing.page
import com.mohannedabuhassira.linkpreview.testing.passValuesThrough
import io.mockk.MockKAnnotations
import io.mockk.impl.annotations.MockK
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PublisherRulesTest {
    @MockK
    private lateinit var textCleaner: TextCleaner

    private lateinit var sut: PublisherRules

    @BeforeEach
    fun setUp() {
        MockKAnnotations.init(this)
        textCleaner.passValuesThrough()
        sut = PublisherRules(textCleaner)
    }

    @Test
    fun `the JSON-LD publisher wins over the site name and app names`() {
        // given
        val page = page {
            property("al:ios:app_name", "BBC: World News & Stories")
            property("og:site_name", "BBC")
            jsonLd("""{"@type": "WebPage", "publisher": {"@type": "Organization", "name": "BBC News"}}""")
        }

        // when
        val publisher = sut.publisher(page)

        // then
        assertEquals("BBC News", publisher)
    }

    @Test
    fun `falls back to the og site name`() {
        // given
        val page = page { property("og:site_name", "The Verge") }

        // when
        val publisher = sut.publisher(page)

        // then
        assertEquals("The Verge", publisher)
    }

    @Test
    fun `falls back to the part of the title after its last separator`() {
        // given
        val page = page { title("Big story | World - Example News") }

        // when
        val publisher = sut.publisher(page)

        // then
        assertEquals("Example News", publisher)
    }

    @Test
    fun `a title without a separator gives no publisher`() {
        // given
        val page = page { title("Big story") }

        // when
        val publisher = sut.publisher(page)

        // then
        assertNull(publisher)
    }
}
