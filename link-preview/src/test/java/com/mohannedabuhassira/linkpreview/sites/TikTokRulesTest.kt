package com.mohannedabuhassira.linkpreview.sites

import com.mohannedabuhassira.linkpreview.clean.text.TextCleaner
import com.mohannedabuhassira.linkpreview.testing.page
import com.mohannedabuhassira.linkpreview.testing.passValuesThrough
import io.mockk.MockKAnnotations
import io.mockk.impl.annotations.MockK
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TikTokRulesTest {
    @MockK
    private lateinit var textCleaner: TextCleaner

    private lateinit var sut: TikTokRules

    @BeforeEach
    fun setUp() {
        MockKAnnotations.init(this)
        textCleaner.passValuesThrough()
        sut = TikTokRules(textCleaner)
    }

    @Test
    fun `a video's author is the name after TikTok in its og title`() {
        // given
        val page = page("https://www.tiktok.com/@scout2015/video/6718335390845095173") {
            property("og:title", "Watch the full video now! TikTok · Scout, Suki & Stella")
        }

        // when
        val author = sut.author(page)
        val title = sut.title(page)

        // then
        assertEquals("Scout, Suki & Stella", author)
        assertEquals("Scout, Suki & Stella (@scout2015) on TikTok", title)
    }

    @Test
    fun `a profile's author is the name before 'on TikTok'`() {
        // given
        val titles = listOf("NASA on TikTok", "NASA (@nasa) | TikTok", "NASA | TikTok")
        val pages = titles.map { title -> page("https://www.tiktok.com/@nasa") { property("og:title", title) } }

        // when
        val authors = pages.map(sut::author)

        // then
        assertEquals(listOf("NASA", "NASA", "NASA"), authors)
    }

    @Test
    fun `without a username in the url the title is the name alone`() {
        // given
        val page = page("https://www.tiktok.com/tag/robots") { property("og:title", "Robots on TikTok") }

        // when
        val title = sut.title(page)

        // then
        assertEquals("Robots", title)
    }

    @Test
    fun `a video's date is read from its id`() {
        // given
        val page = page("https://www.tiktok.com/@temsbaby/video/7625065799304138005?lang=en")

        // when
        val date = sut.date(page)

        // then
        assertEquals("2026-04-05T00:29:37.000Z", date)
    }

    @Test
    fun `a page that isn't a video has no date`() {
        // given
        val pages = listOf(
            page("https://www.tiktok.com/@nasa"),
            page("https://www.tiktok.com/@nasa/video/e1lxjg8m0kw3dh"),
        )

        // when
        val dates = pages.map(sut::date)

        // then
        assertEquals(listOf(null, null), dates)
    }

    @Test
    fun `a page without an og title is left to the rules for every page`() {
        // given
        val page = page("https://www.tiktok.com/@nasa") { title("TikTok - Make Your Day") }

        // when
        val fields = listOf(sut.author(page), sut.title(page))

        // then
        assertEquals(listOf(null, null), fields)
    }

    @Test
    fun `the publisher is TikTok`() {
        // given
        val page = page("https://www.tiktok.com/@nasa")

        // when
        val publisher = sut.publisher(page)

        // then
        assertEquals("TikTok", publisher)
    }
}
