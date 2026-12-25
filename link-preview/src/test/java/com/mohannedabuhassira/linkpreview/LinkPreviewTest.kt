package com.mohannedabuhassira.linkpreview

import com.mohannedabuhassira.linkpreview.testing.fakeWeb
import com.mohannedabuhassira.linkpreview.testing.htmlPage
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import org.junit.jupiter.api.Test
import java.util.Collections
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LinkPreviewTest {

    /** A client that answers [POST] with the page [pages] holds for each request's User-Agent. */
    private fun botsGet(vararg pages: Pair<String, String>): OkHttpClient {
        val pagesByUserAgent = pages.toMap()
        return fakeWeb(pageFor = { request ->
            if (request.url.toString() == POST) pagesByUserAgent[request.header("User-Agent")] else null
        })
    }

    @Test
    fun `pages are fetched as the given user agents, in order`() = runTest {
        // given
        val userAgents = Collections.synchronizedList(mutableListOf<String?>())
        val sut = LinkPreview(
            fakeWeb(
                pages = mapOf(POST to postPage(title = "Robots")),
                onRequest = { if (it.url.toString() == POST) userAgents += it.header("User-Agent") }
            ),
            userAgents = UserAgents.DEFAULT + "MyBot/1.0",
        )

        // when
        withContext(Dispatchers.Default) { sut.scrape(POST) }

        // then
        assertEquals<List<String?>>(UserAgents.DEFAULT + "MyBot/1.0", userAgents)
    }

    @Test
    fun `a user agent OkHttp refuses is skipped, and the others still give a preview`() = runTest {
        // given
        val logger = mockk<LinkPreviewLogger>(relaxed = true)
        val sut = LinkPreview(
            fakeWeb(pages = mapOf(POST to postPage(title = "Robots"))),
            userAgents = listOf("Bad\nAgent") + UserAgents.DEFAULT,
            logger = logger
        )

        // when
        val metadata = withContext(Dispatchers.Default) { sut.scrape(POST) }

        // then
        assertEquals("Robots", metadata.title)
        verify { logger.log("$POST as Bad\nAgent: the request failed", any<IllegalArgumentException>()) }
    }

    @Test
    fun `a complete page means the other bots aren't asked`() = runTest {
        // given
        val userAgents = Collections.synchronizedList(mutableListOf<String?>())
        val sut = LinkPreview(
            fakeWeb(
                pages = mapOf(POST to postPage(title = "Robots", description = "Full", image = "/a.jpg")),
                onRequest = { if (it.url.toString() == POST) userAgents += it.header("User-Agent") }
            )
        )

        // when
        withContext(Dispatchers.Default) { sut.scrape(POST) }

        // then
        assertEquals(listOf<String?>(UserAgents.DEFAULT.first()), userAgents)
    }

    @Test
    fun `a scraped url isn't fetched again`() = runTest {
        // given
        val fetches = Collections.synchronizedList(mutableListOf<String>())
        val sut = LinkPreview(
            fakeWeb(
                pages = mapOf(POST to postPage(title = "Robots", description = "Full", image = "/a.jpg")),
                onRequest = { if (it.url.toString() == POST) fetches += POST }
            )
        )
        withContext(Dispatchers.Default) { sut.scrape(POST) }

        // when
        val metadata = withContext(Dispatchers.Default) { sut.scrape(POST) }

        // then
        assertEquals("Robots", metadata.title)
        assertEquals(listOf(POST), fetches)
    }

    @Test
    fun `with a cache size of 0 every scrape fetches the page`() = runTest {
        // given
        val fetches = Collections.synchronizedList(mutableListOf<String>())
        val sut = LinkPreview(
            fakeWeb(
                pages = mapOf(POST to postPage(title = "Robots", description = "Full", image = "/a.jpg")),
                onRequest = { if (it.url.toString() == POST) fetches += POST }
            ),
            cacheSize = 0,
        )
        withContext(Dispatchers.Default) { sut.scrape(POST) }

        // when
        withContext(Dispatchers.Default) { sut.scrape(POST) }

        // then
        assertEquals(listOf(POST, POST), fetches)
    }

    @Test
    fun `each user agent's answer is logged`() = runTest {
        // given
        val logger = mockk<LinkPreviewLogger>(relaxed = true)
        val sut = LinkPreview(
            fakeWeb(pages = mapOf(POST to postPage(title = "Robots", description = "Full", image = "/a.jpg"))),
            logger = logger,
        )

        // when
        withContext(Dispatchers.Default) { sut.scrape(POST) }

        // then
        verify { logger.log("$POST as ${UserAgents.DEFAULT.first()}: HTTP 200, 3 of a title, a description and an image", null) }
    }

    @Test
    fun `a page that isn't there is logged for each user agent`() = runTest {
        // given
        val logger = mockk<LinkPreviewLogger>(relaxed = true)
        val sut = LinkPreview(fakeWeb(), logger = logger)

        // when
        withContext(Dispatchers.Default) { sut.scrape(POST) }

        // then
        UserAgents.DEFAULT.forEach { userAgent ->
            verify { logger.log(match { it.startsWith("$POST as $userAgent: HTTP 404") }, null) }
        }
    }

    @Test
    fun `the first bot to get a title, description and image wins`() = runTest {
        // given
        val sut = LinkPreview(
            botsGet(
                FIRST_BOT to postPage(title = "First's", description = "Full", image = "/a.jpg"),
                SECOND_BOT to postPage(title = "Second's"),
                THIRD_BOT to postPage(title = "Third's"),
            ),
            BOTS,
        )

        // when
        val metadata = sut.scrape(POST)

        // then
        assertEquals("First's", metadata.title)
    }

    @Test
    fun `a later bot's complete page wins over an earlier bot's partial one`() = runTest {
        // given
        val sut = LinkPreview(
            botsGet(
                FIRST_BOT to postPage(title = "First's", image = "/a.jpg", description = ""),
                SECOND_BOT to postPage(title = "Second's", image = "/a.jpg"),
                THIRD_BOT to postPage(title = "Third's", description = "Full", image = "/a.jpg"),
            ),
            BOTS,
        )

        // when
        val metadata = sut.scrape(POST)

        // then
        assertEquals("Third's", metadata.title)
        assertEquals("Full", metadata.description)
    }

    @Test
    fun `without a complete page, the one with the most wins, the earliest bot's on a tie`() = runTest {
        // given
        val sut = LinkPreview(
            botsGet(
                FIRST_BOT to postPage(title = "First's"),
                SECOND_BOT to postPage(title = "Second's", description = "Some"),
                THIRD_BOT to postPage(title = "Third's", description = "Other"),
            ),
            BOTS,
        )

        // when
        val metadata = sut.scrape(POST)

        // then
        assertEquals("Second's", metadata.title)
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
                imageUrl = "https://www.news.example.com/img/robot.jpg",
                author = "Jane Doe",
                siteName = "Example News",
                date = "2026-12-01T08:00:00.000Z",
                language = "en",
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
        assertEquals("Facebook", metadata.siteName)
        assertNull(metadata.language)
    }

    @Test
    fun `without a page only the rules that read the url give values`() = runTest {
        // given
        val sut = LinkPreview(fakeWeb())

        // when
        val metadata = sut.scrape("https://x.com/verge/status/957")

        // then
        assertEquals(Metadata(url = "https://x.com/verge/status/957", title = "@verge on X", siteName = "X"), metadata)
    }

    private fun postPage(title: String, description: String? = null, image: String? = null): String = htmlPage(
        listOfNotNull(
            """<meta property="og:title" content="$title">""",
            description?.let { """<meta property="og:description" content="$it">""" },
            image?.let { """<meta property="og:image" content="$it">""" },
        ).joinToString("\n")
    )

    private companion object {
        const val POST = "https://www.example.com/posts/robots"
        const val FIRST_BOT = "FirstBot/1.0"
        const val SECOND_BOT = "SecondBot/1.0"
        const val THIRD_BOT = "ThirdBot/1.0"
        val BOTS = listOf(FIRST_BOT, SECOND_BOT, THIRD_BOT)
    }
}
