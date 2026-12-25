package com.mohannedabuhassira.linkpreview.sites

import com.mohannedabuhassira.linkpreview.clean.text.TextCleaner
import com.mohannedabuhassira.linkpreview.clean.url.ImageUrlCleaner
import com.mohannedabuhassira.linkpreview.testing.page
import com.mohannedabuhassira.linkpreview.testing.passValuesThrough
import io.mockk.MockKAnnotations
import io.mockk.every
import io.mockk.impl.annotations.MockK
import io.mockk.verify
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class InstagramRulesTest {
    @MockK
    private lateinit var textCleaner: TextCleaner

    @MockK
    private lateinit var imageUrlCleaner: ImageUrlCleaner

    private lateinit var sut: InstagramRules

    @BeforeEach
    fun setUp() {
        MockKAnnotations.init(this)
        textCleaner.passValuesThrough()
        imageUrlCleaner.passValuesThrough()
        sut = InstagramRules(textCleaner, imageUrlCleaner)
    }

    private val postPage = page("https://www.instagram.com/p/Dgs331wIy15/") {
        property("og:title", "Albina on Instagram: \"Caption\"")
        meta("twitter:title", "Albina (@albiinabajraktari) • Instagram photo")
        property("og:description", "3,262 likes, 0 comments - albiinabajraktari on December 8, 2026: \"Caption\"")
        link("apple-touch-icon", "/touch-76.png", sizes = "76x76")
        link("apple-touch-icon", "/touch-180.png", sizes = "180x180")
    }

    @Test
    fun `a post's title is its twitter title`() {
        // given
        val page = postPage

        // when
        val title = sut.title(page)

        // then
        assertEquals("Albina (@albiinabajraktari) • Instagram photo", title)
    }

    @Test
    fun `a post's author is the name before 'on Instagram' in its og title`() {
        // given
        val page = postPage

        // when
        val author = sut.author(page)

        // then
        assertEquals("Albina", author)
    }

    @Test
    fun `a post's date is read from its og description`() {
        // given
        val page = postPage

        // when
        val date = sut.date(page)

        // then
        assertEquals("2026-12-08T00:00:00.000Z", date)
    }

    @Test
    fun `a post's date that isn't a real day is ignored`() {
        // given
        val page = page("https://www.instagram.com/p/abc/") {
            property("og:description", "3,262 likes, 0 comments - albiinabajraktari on February 30, 2026: \"Caption\"")
        }

        // when
        val date = sut.date(page)

        // then
        assertEquals(null, date)
    }

    @Test
    fun `a profile has no author, as its og title isn't 'name on Instagram'`() {
        // given
        val page = page("https://www.instagram.com/nasa/") {
            property("og:title", "NASA (@nasa) • Instagram profile")
        }

        // when
        val author = sut.author(page)

        // then
        assertNull(author)
    }

    @Test
    fun `a description is the caption quoted after its counts`() {
        // given
        val descriptions = listOf(
            "3,262 likes, 0 comments - albiinabajraktari on December 8, 2026: \"Robots are here\"",
            "1,223 likes: \"Robots are here",
        )
        val pages = descriptions.map { description ->
            page("https://www.instagram.com/p/1/") { property("og:description", description) }
        }

        // when
        val result = pages.map(sut::description)

        // then
        assertEquals(listOf("Robots are here", "Robots are here"), result)
    }

    @Test
    fun `a profile's description is the bio quoted in its description tag`() {
        // given
        val page = page("https://www.instagram.com/nasa/") {
            property("og:description", "104M Followers, 96 Following, 5,062 Posts - See Instagram photos and videos from NASA (@nasa)")
            meta("description", "104M Followers, 96 Following, 5,062 Posts - NASA (@nasa) on Instagram: \"Exploring the universe\"")
        }

        // when
        val description = sut.description(page)

        // then
        assertEquals("Exploring the universe", description)
    }

    @Test
    fun `a caption without counts is left to the rules for every page`() {
        // given
        val page = page("https://www.instagram.com/p/1/") {
            property("og:description", "Robots are here: \"quoted\" and more")
        }

        // when
        val description = sut.description(page)

        // then
        assertNull(description)
    }

    @Test
    fun `the logo is the 180px apple touch icon`() {
        // given
        val page = postPage

        // when
        val logo = sut.logoUrl(page)

        // then
        assertEquals("/touch-180.png", logo)
    }
}
