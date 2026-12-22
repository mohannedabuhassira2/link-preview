package com.mohannedabuhassira.linkpreview.fetch

import com.mohannedabuhassira.linkpreview.testing.fakeWeb
import com.mohannedabuhassira.linkpreview.testing.htmlPage
import kotlinx.coroutines.test.runTest
import okhttp3.Request
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class LoadableImageTest {
    private val requests = mutableListOf<Request>()

    private lateinit var sut: LoadableImage

    @BeforeEach
    fun setUp() {
        sut = LoadableImage(
            fakeWeb(
                pages = mapOf(HTML_PAGE to htmlPage("<title>Log in</title>")),
                images = setOf(IMAGE),
                onRequest = { requests += it }
            )
        )
    }

    @Test
    fun `only a url that answers with an image loads`() = runTest {
        // given
        val urls = listOf(IMAGE, HTML_PAGE, MISSING, "not a url")

        // when
        val loads = urls.map { sut.loads(it) }

        // then
        assertEquals(listOf(true, false, false, false), loads)
    }

    @Test
    fun `an image is checked with a get for its first byte, not a download`() = runTest {
        // given
        val url = IMAGE

        // when
        sut.loads(url)

        // then
        val request = requests.single()
        assertEquals("GET", request.method)
        assertEquals("bytes=0-0", request.header("Range"))
    }

    private companion object {
        const val IMAGE = "https://cdn.example.com/photo.jpg"
        const val HTML_PAGE = "https://images.example.com/bots/photo"
        const val MISSING = "https://cdn.example.com/gone.jpg"
    }
}
