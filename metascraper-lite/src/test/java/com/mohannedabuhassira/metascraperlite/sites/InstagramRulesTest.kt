package com.mohannedabuhassira.metascraperlite.sites

import com.mohannedabuhassira.metascraperlite.clean.ImageUrlCleaner
import com.mohannedabuhassira.metascraperlite.clean.TextCleaner
import com.mohannedabuhassira.metascraperlite.testing.page
import com.mohannedabuhassira.metascraperlite.testing.passValuesThrough
import io.mockk.MockKAnnotations
import io.mockk.every
import io.mockk.impl.annotations.MockK
import io.mockk.verify
import kotlinx.coroutines.test.runTest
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
        raw("""<script>{"image_versions2":{"candidates":[{"height":1350,"url":"https:\/\/cdn.example.com\/1080.jpg?a=1&b=2","width":1080}]}}</script>""")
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
    fun `the logo is the 180px apple touch icon`() {
        // given
        val page = postPage

        // when
        val logo = sut.logo(page)

        // then
        assertEquals("/touch-180.png", logo)
    }

    @Test
    fun `a post's image is the full-size version from its image data`() = runTest {
        // given
        val page = postPage

        // when
        val image = sut.image(page)

        // then
        assertEquals("https://cdn.example.com/1080.jpg?a=1&b=2", image)
    }

    @Test
    fun `a profile leaves its image to the rules for every page`() = runTest {
        // given
        val page = page("https://www.instagram.com/albiinabajraktari/") {
            raw("""<script>{"image_versions2":{"candidates":[{"url":"https://cdn.example.com/1080.jpg"}]}}</script>""")
        }

        // when
        val image = sut.image(page)

        // then
        assertNull(image)
        verify(exactly = 0) { imageUrlCleaner.clean(any(), any()) }
    }
}
