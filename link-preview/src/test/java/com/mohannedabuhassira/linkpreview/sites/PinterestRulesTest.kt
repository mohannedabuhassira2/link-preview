package com.mohannedabuhassira.linkpreview.sites

import com.mohannedabuhassira.linkpreview.clean.url.ImageUrlCleaner
import com.mohannedabuhassira.linkpreview.testing.page
import com.mohannedabuhassira.linkpreview.testing.passValuesThrough
import io.mockk.MockKAnnotations
import io.mockk.impl.annotations.MockK
import kotlinx.coroutines.test.runTest
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PinterestRulesTest {
    @MockK
    private lateinit var imageUrlCleaner: ImageUrlCleaner

    private lateinit var sut: PinterestRules

    @BeforeEach
    fun setUp() {
        MockKAnnotations.init(this)
        imageUrlCleaner.passValuesThrough()
        sut = PinterestRules(imageUrlCleaner)
    }

    @Test
    fun `handles pinterest's domains and its short links only`() {
        // given
        val urls = listOf(
            "https://www.pinterest.com/pin/123/",
            "https://de.pinterest.de/pin/123/",
            "https://www.pinterest.co.uk/pin/123/",
            "https://pin.it/abc",
            "https://example.com/pin/123/",
        )

        // when
        val handled = urls.map { sut.test(it.toHttpUrl()) }

        // then
        assertEquals(listOf(true, true, true, true, false), handled)
    }

    @Test
    fun `a generic share card is replaced by the pin's json-ld image`() = runTest {
        // given
        val page = page(PIN_URL) {
            property("og:image", "https://s.pinimg.com/images/default_open_graph.jpg")
            jsonLd("""{"@type":"SocialMediaPosting","mainEntity":{"image":{"contentUrl":"https://i.pinimg.com/pin.jpg"}}}""")
        }

        // when
        val image = sut.image(page)

        // then
        assertEquals("https://i.pinimg.com/pin.jpg", image)
    }

    @Test
    fun `a pin's own og image is left to the rules for every page`() = runTest {
        // given
        val page = page(PIN_URL) {
            property("og:image", "https://i.pinimg.com/736x/pin.jpg")
            jsonLd("""{"@type":"SocialMediaPosting","mainEntity":{"image":{"contentUrl":"https://i.pinimg.com/other.jpg"}}}""")
        }

        // when
        val image = sut.image(page)

        // then
        assertNull(image)
    }

    @Test
    fun `a generic share card without json-ld is left to the rules for every page`() = runTest {
        // given
        val page = page(PIN_URL) {
            property("og:image", "https://s.pinimg.com/images/default_open_graph.jpg")
        }

        // when
        val image = sut.image(page)

        // then
        assertNull(image)
    }

    private companion object {
        const val PIN_URL = "https://www.pinterest.com/pin/123/"
    }
}
