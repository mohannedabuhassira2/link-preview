package com.mohannedabuhassira.metascraperlite.sites

import com.mohannedabuhassira.metascraperlite.clean.DateCleaner
import com.mohannedabuhassira.metascraperlite.clean.ImageUrlCleaner
import com.mohannedabuhassira.metascraperlite.clean.TextCleaner
import com.mohannedabuhassira.metascraperlite.clean.UrlCleaner
import com.mohannedabuhassira.metascraperlite.testing.page
import com.mohannedabuhassira.metascraperlite.testing.passValuesThrough
import io.mockk.MockKAnnotations
import io.mockk.impl.annotations.MockK
import kotlinx.coroutines.test.runTest
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class XRulesTest {
    @MockK
    private lateinit var textCleaner: TextCleaner

    @MockK
    private lateinit var dateCleaner: DateCleaner

    @MockK
    private lateinit var urlCleaner: UrlCleaner

    @MockK
    private lateinit var imageUrlCleaner: ImageUrlCleaner

    private lateinit var sut: XRules

    @BeforeEach
    fun setUp() {
        MockKAnnotations.init(this)
        textCleaner.passValuesThrough()
        dateCleaner.passValuesThrough()
        urlCleaner.passValuesThrough()
        imageUrlCleaner.passValuesThrough()
        sut = XRules(textCleaner, dateCleaner, urlCleaner, imageUrlCleaner)
    }

    private val profilePage = page("https://x.com/nasa") {
        property("og:title", "NASA (@NASA) on X")
        property("og:description", "Making the seemingly impossible, possible.")
        property("og:image", "https://pbs.twimg.com/profile_images/1/a_200x200.jpg")
    }

    @Test
    fun `handles x and twitter links only`() {
        // given
        val urls = listOf("https://x.com/nasa", "https://mobile.twitter.com/nasa", "https://example.com/nasa")

        // when
        val handled = urls.map { sut.test(it.toHttpUrl()) }

        // then
        assertEquals(listOf(true, true, false), handled)
    }

    @Test
    fun `a profile's title is its name and the username from the url`() {
        // given
        val page = profilePage

        // when
        val title = sut.title(page)

        // then
        assertEquals("NASA (@nasa) on X", title)
    }

    @Test
    fun `a profile's author is the name in its og title`() {
        // given
        val page = profilePage

        // when
        val author = sut.author(page)

        // then
        assertEquals("NASA", author)
    }

    @Test
    fun `a profile's description is its og description`() {
        // given
        val page = profilePage

        // when
        val description = sut.description(page)

        // then
        assertEquals("Making the seemingly impossible, possible.", description)
    }

    @Test
    fun `a profile's avatar is swapped for its larger version`() = runTest {
        // given
        val page = profilePage

        // when
        val image = sut.image(page)

        // then
        assertEquals("https://pbs.twimg.com/profile_images/1/a_400x400.jpg", image)
    }

    @Test
    fun `a post still gets a title from its url when the page is empty`() {
        // given
        val page = page("https://x.com/verge/status/957")

        // when
        val title = sut.title(page)
        val description = sut.description(page)

        // then
        assertEquals("@verge on X", title)
        assertNull(description)
    }
}
