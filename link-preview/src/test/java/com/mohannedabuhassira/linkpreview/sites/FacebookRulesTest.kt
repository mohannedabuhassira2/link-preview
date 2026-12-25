package com.mohannedabuhassira.linkpreview.sites

import com.mohannedabuhassira.linkpreview.clean.text.TextCleaner
import com.mohannedabuhassira.linkpreview.testing.page
import com.mohannedabuhassira.linkpreview.testing.passValuesThrough
import io.mockk.MockKAnnotations
import io.mockk.impl.annotations.MockK
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class FacebookRulesTest {
    @MockK
    private lateinit var textCleaner: TextCleaner

    private lateinit var sut: FacebookRules

    @BeforeEach
    fun setUp() {
        MockKAnnotations.init(this)
        textCleaner.passValuesThrough()
        sut = FacebookRules(textCleaner)
    }

    @Test
    fun `handles facebook links and its short links only`() {
        // given
        val urls = listOf(
            "https://www.facebook.com/SpaceAgency",
            "https://m.facebook.com/SpaceAgency",
            "https://fb.watch/AbCdEf/",
            "https://fb.me/SpaceAgency",
            "https://example.com/SpaceAgency",
        )

        // when
        val handled = urls.map { sut.test(it.toHttpUrl()) }

        // then
        assertEquals(listOf(true, true, true, true, false), handled)
    }

    @Test
    fun `a video's poster is the last part after its counts and caption`() {
        // given
        val titles = listOf(
            "7.3K views · 122 reactions | Robots are here | Jane Doe",
            "7.339\u00A0Aufrufe · 122\u00A0Reaktionen | Robots | are here | Jane Doe",
        )
        val pages = titles.map { title -> page("https://www.facebook.com/reel/1") { property("og:title", title) } }

        // when
        val authors = pages.map(sut::author)

        // then
        assertEquals(listOf("Jane Doe", "Jane Doe"), authors)
    }

    @Test
    fun `a video title without the poster gives no author`() {
        // given
        val titles = listOf(
            "7.3K views · 122 reactions | Robots are here",
            "10M views · 121K reactions\nReel By Jane Doe",
        )
        val pages = titles.map { title -> page("https://www.facebook.com/reel/1") { property("og:title", title) } }

        // when
        val authors = pages.map(sut::author)

        // then
        assertEquals(listOf(null, null), authors)
    }

    @Test
    fun `a photo's poster is the name after its cut caption`() {
        // given
        val page = page("https://www.facebook.com/photo/?fbid=1") {
            property("og:title", "Robots... - Jane Doe - Robot Club")
        }

        // when
        val author = sut.author(page)

        // then
        assertEquals("Jane Doe - Robot Club", author)
    }

    @Test
    fun `a post's poster is its og title, even where its document title has the caption`() {
        // given
        val page = page("https://www.facebook.com/jane/posts/1") {
            title("Robots are... - Jane Doe | Facebook")
            property("og:title", "Jane Doe")
        }

        // when
        val author = sut.author(page)

        // then
        assertEquals("Jane Doe", author)
    }

    @Test
    fun `a profile's poster is its og title`() {
        // given
        val page = page("https://www.facebook.com/NASA") {
            title("NASA - National Aeronautics and Space Administration")
            property("og:title", "NASA - National Aeronautics and Space Administration")
        }

        // when
        val author = sut.author(page)

        // then
        assertEquals("NASA - National Aeronautics and Space Administration", author)
    }

    @Test
    fun `the title is the poster on Facebook`() {
        // given
        val page = page("https://www.facebook.com/jane/posts/1") { property("og:title", "Jane Doe") }

        // when
        val title = sut.title(page)

        // then
        assertEquals("Jane Doe on Facebook", title)
    }

    @Test
    fun `a page behind the login wall is left to the rules for every page`() {
        // given
        val page = page("https://www.facebook.com/photo/?fbid=1") { title("Facebook") }

        // when
        val fields = listOf(sut.author(page), sut.title(page))

        // then
        assertEquals(listOf(null, null), fields)
    }

    @Test
    fun `the site name is always Facebook and the page's language isn't read`() {
        // given
        val page = page("https://www.facebook.com/jane")

        // when
        val siteName = sut.siteName(page)

        // then
        assertEquals("Facebook", siteName)
        assertFalse(sut.readsLanguage)
    }
}
