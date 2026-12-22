package com.mohannedabuhassira.linkpreview

import com.mohannedabuhassira.linkpreview.testing.fakeWeb
import com.mohannedabuhassira.linkpreview.testing.htmlPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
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
    fun `pages are fetched as the user agents it's given, in their order`() = runTest {
        // given
        val userAgents = mutableListOf<String?>()
        val sut = LinkPreview(
            fakeWeb(
                pages = mapOf(POST to postPage(title = "Robots")),
                onRequest = { if (it.url.toString() == POST) userAgents += it.header("User-Agent") }
            ),
            userAgents = listOf("MyBot/1.0") + UserAgents.LINK_PREVIEW_BOTS
        )

        // when
        sut.scrape(POST)

        // then
        assertEquals<List<String?>>(listOf("MyBot/1.0") + UserAgents.LINK_PREVIEW_BOTS, userAgents)
    }

    @Test
    fun `no user agents can't fetch anything`() {
        // given
        val userAgents = emptyList<String>()

        // when
        val failure = runCatching { LinkPreview(fakeWeb(), userAgents) }.exceptionOrNull()

        // then
        assertIs<IllegalArgumentException>(failure)
    }

    @Test
    fun `the first bot to get a title, description and image wins`() = runTest {
        // given
        val sut = LinkPreview(
            botsGet(
                UserAgents.WHATSAPP to postPage(title = "WhatsApp's", description = "Full", image = "/a.jpg"),
                UserAgents.SLACKBOT to postPage(title = "Slackbot's"),
                UserAgents.FACEBOOK to postPage(title = "Facebook's"),
            )
        )

        // when
        val metadata = sut.scrape(POST)

        // then
        assertEquals("WhatsApp's", metadata.title)
    }

    @Test
    fun `a later bot's complete page wins over an earlier bot's partial one`() = runTest {
        // given
        val sut = LinkPreview(
            botsGet(
                UserAgents.WHATSAPP to postPage(title = "WhatsApp's", image = "/a.jpg", description = ""),
                UserAgents.SLACKBOT to postPage(title = "Slackbot's", image = "/a.jpg"),
                UserAgents.FACEBOOK to postPage(title = "Facebook's", description = "Full", image = "/a.jpg"),
            )
        )

        // when
        val metadata = sut.scrape(POST)

        // then
        assertEquals("Facebook's", metadata.title)
        assertEquals("Full", metadata.description)
    }

    @Test
    fun `without a complete page, the one with the most wins, the earliest bot's on a tie`() = runTest {
        // given
        val sut = LinkPreview(
            botsGet(
                UserAgents.WHATSAPP to postPage(title = "WhatsApp's"),
                UserAgents.SLACKBOT to postPage(title = "Slackbot's", description = "Some"),
                UserAgents.FACEBOOK to postPage(title = "Facebook's", description = "Other"),
            )
        )

        // when
        val metadata = sut.scrape(POST)

        // then
        assertEquals("Slackbot's", metadata.title)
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
        val sut = LinkPreview(fakeWeb(pages = mapOf(url to page), images = setOf("https://www.news.example.com/img/robot.jpg")))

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

    @Test
    fun `an image that loads is kept without asking the other bots`() = runTest {
        // given
        val userAgents = mutableListOf<String?>()
        val sut = LinkPreview(
            fakeWeb(
                pages = mapOf(POST to postWith(CDN_IMAGE)),
                images = setOf(CDN_IMAGE),
                onRequest = { if (it.url.toString() == POST) userAgents += it.header("User-Agent") }
            )
        )

        // when
        val metadata = withContext(Dispatchers.Default) { sut.scrape(POST) }

        // then
        assertEquals(CDN_IMAGE, metadata.image)
        assertEquals(listOf<String?>(UserAgents.WHATSAPP), userAgents)
    }

    @Test
    fun `an image that doesn't load for any client is swapped for the one another bot gets`() = runTest {
        // given
        val sut = LinkPreview(
            fakeWeb(
                images = setOf(CDN_IMAGE),
                pageFor = { request ->
                    when (request.url.toString()) {
                        BOT_ONLY_IMAGE -> htmlPage("<title>Log in</title>")
                        POST -> postWith(if (request.header("User-Agent") == UserAgents.WHATSAPP) BOT_ONLY_IMAGE else CDN_IMAGE)
                        else -> null
                    }
                }
            )
        )

        // when
        val metadata = sut.scrape(POST)

        // then
        assertEquals(CDN_IMAGE, metadata.image)
        assertEquals("Robots", metadata.title)
    }

    @Test
    fun `an image that doesn't load is left out when no other bot gets one that does`() = runTest {
        // given
        val sut = LinkPreview(fakeWeb(pages = mapOf(POST to postWith(BOT_ONLY_IMAGE))))

        // when
        val metadata = sut.scrape(POST)

        // then
        assertNull(metadata.image)
        assertEquals("Robots", metadata.title)
    }

    @Test
    fun `pages the other bots already got are read for an image, not fetched again`() = runTest {
        // given
        val requests = mutableListOf<String?>()
        val sut = LinkPreview(
            fakeWeb(
                images = setOf(CDN_IMAGE),
                onRequest = { if (it.url.toString() == POST) requests += it.header("User-Agent") },
                pageFor = { request ->
                    when {
                        request.url.toString() != POST -> null
                        request.header("User-Agent") == UserAgents.WHATSAPP -> postPage(title = "Robots", image = BOT_ONLY_IMAGE)
                        else -> postPage(title = "Robots", image = CDN_IMAGE)
                    }
                }
            )
        )

        // when
        val metadata = sut.scrape(POST)

        // then
        assertEquals(CDN_IMAGE, metadata.image)
        assertEquals<List<String?>>(UserAgents.LINK_PREVIEW_BOTS, requests)
    }

    private fun postPage(title: String, description: String? = null, image: String? = null): String = htmlPage(
        listOfNotNull(
            """<meta property="og:title" content="$title">""",
            description?.let { """<meta property="og:description" content="$it">""" },
            image?.let { """<meta property="og:image" content="$it">""" },
        ).joinToString("\n")
    )

    private fun postWith(image: String): String = htmlPage(
        """
        <meta property="og:title" content="Robots">
        <meta property="og:description" content="About robots">
        <meta property="og:url" content="$POST">
        <meta property="og:image" content="$image">
        """
    )

    private companion object {
        const val POST = "https://www.example.com/posts/robots"
        const val BOT_ONLY_IMAGE = "https://images.example.com/bots/photo"
        const val CDN_IMAGE = "https://cdn.example.com/photo.jpg"
    }
}
