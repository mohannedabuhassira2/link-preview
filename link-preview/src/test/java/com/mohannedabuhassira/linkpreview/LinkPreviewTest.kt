package com.mohannedabuhassira.linkpreview

import com.mohannedabuhassira.linkpreview.testing.fakeWeb
import com.mohannedabuhassira.linkpreview.testing.htmlPage
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LinkPreviewTest {

    /** The User-Agent of the first request [LinkPreview.scrape] makes for [url]. */
    private suspend fun firstUserAgentSentFor(url: String): String? {
        val sent = mutableListOf<String?>()
        val client = fakeWeb(
            pages = mapOf(url to htmlPage("<title>Page</title>")),
            onRequest = { sent += it.header("User-Agent") }
        )
        LinkPreview(client).scrape(url)
        return sent.first()
    }

    @Test
    fun `meta's sites are fetched as facebook's crawler, other sites as link-preview bots`() = runTest {
        // given
        val expected = mapOf(
            "https://www.instagram.com/p/abc/" to UserAgents.FACEBOOK_CRAWLER,
            "https://www.threads.com/@user/post/1" to UserAgents.FACEBOOK_CRAWLER,
            "https://www.reddit.com/r/android/" to UserAgents.WHATSAPP,
        )

        // when
        val sent = expected.keys.associateWith { firstUserAgentSentFor(it) }

        // then
        assertEquals(expected, sent)
    }

    @Test
    fun `scrape reads every field from the fetched head`() = runTest {
        // given
        val url = "https://www.news.example.com/2026/robots"
        val page = htmlPage(
            """
            <title>Robots are here | Example News</title>
            <meta property="og:title" content="   ">
            <meta name="twitter:title" content="Robots   are here">
            <meta property="og:image" content="https://facebook.com/tr?id=1">
            <meta name="twitter:image" content="/img/robot.jpg">
            <meta name="author" content="By Jane Doe">
            <meta property="article:published_time" content="2026-12-01T10:00:00+02:00">
            <meta property="og:locale" content="en_US">
            <script type="application/ld+json">{"publisher": {"name": "Example News"}}</script>
            """
        )
        val sut = LinkPreview(fakeWeb(pages = mapOf(url to page)))

        // when
        val metadata = sut.scrape(url)

        // then
        assertEquals(
            Metadata(
                url = url,
                title = "Robots are here",
                image = "https://www.news.example.com/img/robot.jpg",
                author = "Jane Doe",
                publisher = "Example News",
                date = "2026-12-01T08:00:00.000Z",
                lang = "en",
            ),
            metadata
        )
    }

    @Test
    fun `facebook pages get no language, as their locale is the viewer's`() = runTest {
        // given
        val url = "https://www.facebook.com/jane.doe/posts/123/"
        val page = htmlPage(
            """
            <meta property="og:title" content="Jane Doe">
            <meta property="og:description" content="هذا منشور">
            <meta property="og:locale" content="en_US">
            """
        )
        val sut = LinkPreview(fakeWeb(pages = mapOf(url to page)))

        // when
        val metadata = sut.scrape(url)

        // then
        assertEquals("Jane Doe on Facebook", metadata.title)
        assertEquals("Facebook", metadata.publisher)
        assertNull(metadata.lang)
    }

    @Test
    fun `without a page only the rules that read the url give values`() = runTest {
        // given
        val sut = LinkPreview(fakeWeb())

        // when
        val metadata = sut.scrape("https://x.com/verge/status/957")

        // then
        assertEquals(Metadata(url = "https://x.com/verge/status/957", title = "@verge on X", publisher = "X"), metadata)
    }
}
