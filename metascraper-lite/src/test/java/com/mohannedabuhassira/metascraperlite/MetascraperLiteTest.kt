package com.mohannedabuhassira.metascraperlite

import kotlinx.coroutines.test.runTest
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MetascraperLiteTest {

    /** Serves [pages] by URL; anything else is a 404, including YouTube's thumbnail checks. */
    private fun scraper(pages: Map<String, String>, reachable: Set<String> = emptySet()): MetascraperLite {
        val client = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                val url = chain.request().url.toString()
                val html = pages[url]
                val code = if (html != null || url in reachable) 200 else 404
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(code)
                    .message("")
                    .body((html ?: "").toResponseBody("text/html; charset=utf-8".toMediaType()))
                    .build()
            })
            .build()
        return MetascraperLite(client)
    }

    /** The User-Agent of each request [MetascraperLite.scrape] makes for [url]. */
    private suspend fun userAgentsSentFor(url: String): List<String> {
        val sent = mutableListOf<String>()
        val client = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                sent += chain.request().header("User-Agent").orEmpty()
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("")
                    .body(head("<title>Page</title>").toResponseBody("text/html".toMediaType()))
                    .build()
            })
            .build()
        MetascraperLite(client).scrape(url)
        return sent
    }

    @Test
    fun `meta's sites are fetched as facebook's crawler, other sites as link-preview bots`() = runTest {
        assertEquals(listOf(UserAgents.FACEBOOK_CRAWLER), userAgentsSentFor("https://www.instagram.com/p/abc/"))
        assertEquals(listOf(UserAgents.FACEBOOK_CRAWLER), userAgentsSentFor("https://www.threads.com/@user/post/1"))
        assertEquals(UserAgents.WHATSAPP, userAgentsSentFor("https://www.reddit.com/r/android/").first())
    }

    private fun head(content: String) = "<html><head>$content</head><body><h1>Body title</h1></body></html>"

    @Test
    fun `generic rules prefer og tags over twitter tags`() = runTest {
        val url = "https://example.com/post"
        val metadata = scraper(
            mapOf(
                url to head(
                    """
                    <title>Document title</title>
                    <meta name="twitter:title" content="Twitter title">
                    <meta property="og:title" content="OG title">
                    <meta name="twitter:description" content="Twitter description">
                    <meta property="og:description" content="OG description">
                    <meta name="twitter:image" content="https://example.com/twitter.jpg">
                    <meta property="og:image" content="/og.jpg">
                    """
                )
            )
        ).scrape(url)

        assertEquals("OG title", metadata.title)
        assertEquals("OG description", metadata.description)
        assertEquals("https://example.com/og.jpg", metadata.image)
    }

    @Test
    fun `generic rules fall back to the document title, JSON-LD and the title suffix`() = runTest {
        val url = "https://news.example.com/a"
        val metadata = scraper(
            mapOf(
                url to head(
                    """
                    <title>Big story - Example News</title>
                    <script type="application/ld+json">
                      {"@context": "https://schema.org", "@graph": [
                        {"@type": "NewsArticle", "description": "From JSON-LD",
                         "image": {"url": "https://cdn.example.com/a.jpg"}}
                      ]}
                    </script>
                    """
                )
            )
        ).scrape(url)

        assertEquals("Big story - Example News", metadata.title)
        assertEquals("From JSON-LD", metadata.description)
        assertEquals("https://cdn.example.com/a.jpg", metadata.image)
        assertEquals("Example News", metadata.publisher)
    }

    @Test
    fun `JSON-LD publisher wins over app names`() = runTest {
        val url = "https://www.bbc.com/news"
        val metadata = scraper(
            mapOf(
                url to head(
                    """
                    <meta property="al:ios:app_name" content="BBC: World News &amp; Stories">
                    <script type="application/ld+json">
                      {"@type": "WebPage", "publisher": {"@type": "Organization", "name": "BBC News"}}
                    </script>
                    """
                )
            )
        ).scrape(url)

        assertEquals("BBC News", metadata.publisher)
    }

    @Test
    fun `image tags pointing at video files are skipped`() = runTest {
        val url = "https://example.com/v"
        val metadata = scraper(
            mapOf(
                url to head(
                    """
                    <meta property="og:image" content="https://example.com/clip.mp4">
                    <meta name="twitter:image" content="https://example.com/poster.jpg">
                    """
                )
            )
        ).scrape(url)

        assertEquals("https://example.com/poster.jpg", metadata.image)
    }

    @Test
    fun `x profile title, description and enlarged avatar`() = runTest {
        val url = "https://x.com/nasa"
        val metadata = scraper(
            mapOf(
                url to head(
                    """
                    <meta property="og:title" content="NASA (@NASA) on X">
                    <meta property="og:description" content="Making the seemingly impossible, possible.">
                    <meta property="og:image" content="https://pbs.twimg.com/profile_images/1/a_200x200.jpg">
                    <meta name="twitter:image" content="https://pbs.twimg.com/profile_banners/1/b">
                    """
                )
            )
        ).scrape(url)

        assertEquals("NASA (@nasa) on X", metadata.title)
        assertEquals("Making the seemingly impossible, possible.", metadata.description)
        assertEquals("https://pbs.twimg.com/profile_images/1/a_400x400.jpg", metadata.image)
        assertEquals("NASA", metadata.author)
        assertEquals("X", metadata.publisher)
    }

    @Test
    fun `reddit uses the document title and meta description`() = runTest {
        val url = "https://www.reddit.com/r/whatisit/comments/abc/found/"
        val metadata = scraper(
            mapOf(
                url to head(
                    """
                    <title>Found at a cloth swap party – what is it? : r/whatisit</title>
                    <meta property="og:title" content="From the whatisit community on Reddit: Found at a cloth swap party">
                    <meta property="og:description" content="Explore this post and more from the whatisit community">
                    <meta name="description" content="24K votes, 728 comments. Hey, this was found...">
                    """
                )
            )
        ).scrape(url)

        assertEquals("Found at a cloth swap party – what is it? : r/whatisit", metadata.title)
        assertEquals("24K votes, 728 comments. Hey, this was found…", metadata.description)
        assertEquals("Reddit", metadata.publisher)
    }

    @Test
    fun `instagram reads title, author, date, logo and the image_versions2 candidate`() = runTest {
        val url = "https://www.instagram.com/p/Dgs331wIy15/"
        val metadata = scraper(
            mapOf(
                url to head(
                    """
                    <meta property="og:title" content="Albina on Instagram: &quot;Caption&quot;">
                    <meta name="twitter:title" content="Albina (@albiinabajraktari) • Instagram photo">
                    <meta property="og:description" content="3,262 likes, 0 comments - albiinabajraktari on December 8, 2026: &quot;Caption&quot;">
                    <meta property="og:image" content="https://cdn.example.com/640.jpg">
                    <link rel="icon" sizes="192x192" href="/icon-192.png">
                    <link rel="apple-touch-icon" sizes="76x76" href="/touch-76.png">
                    <link rel="apple-touch-icon" sizes="180x180" href="/touch-180.png">
                    <script>{"image_versions2":{"candidates":[{"height":1350,"url":"https:\/\/cdn.example.com\/1080.jpg?a=1\u0026b=2","width":1080}]}}</script>
                    """
                )
            )
        ).scrape(url)

        assertEquals("Albina (@albiinabajraktari) • Instagram photo", metadata.title)
        assertEquals("Albina", metadata.author)
        assertEquals("2026-12-08T00:00:00.000Z", metadata.date)
        assertEquals("https://www.instagram.com/touch-180.png", metadata.logo)
        assertEquals("https://cdn.example.com/1080.jpg?a=1&b=2", metadata.image)
    }

    @Test
    fun `instagram falls back to og image outside post pages`() = runTest {
        val url = "https://www.instagram.com/albiinabajraktari/"
        val metadata = scraper(
            mapOf(
                url to head(
                    """
                    <meta property="og:image" content="https://cdn.example.com/profile.jpg">
                    <script>{"image_versions2":{"candidates":[{"url":"https://cdn.example.com/1080.jpg"}]}}</script>
                    """
                )
            )
        ).scrape(url)

        assertEquals("https://cdn.example.com/profile.jpg", metadata.image)
        assertNull(metadata.date)
    }

    @Test
    fun `tiktok splits the bot share title as metascraper does and reads the date from the video id`() = runTest {
        val url = "https://www.tiktok.com/@temsbaby/video/7625065799304138005"
        val metadata = scraper(
            mapOf(url to head("""<meta property="og:title" content="Watch the full video now! TikTok · Tems">"""))
        ).scrape(url)

        assertEquals("Watch the full video now! TikTok · Tems (@temsbaby) on TikTok", metadata.title)
        assertEquals("Watch the full video now! TikTok · Tems", metadata.author)
        assertEquals("2026-04-05T00:29:37.000Z", metadata.date)
        assertNull(metadata.description)
    }

    @Test
    fun `tiktok prefers the rehydration data when the page has it`() = runTest {
        val url = "https://www.tiktok.com/@scout2015/video/abc"
        val scope = """
            {"__DEFAULT_SCOPE__":{"webapp.video-detail":{"itemInfo":{"itemStruct":{
              "desc":"Scramble up ur name & I’ll try to guess it",
              "createTime":"1589470496",
              "author":{"nickname":"Scout, Suki & Stella","uniqueId":"scout2015"},
              "video":{"cover":"https://cdn.example.com/cover.jpg"}
            }}}}}
        """.trimIndent()
        val metadata = scraper(
            mapOf(
                url to head(
                    """
                    <meta property="og:title" content="Someone else on TikTok">
                    <script id="__UNIVERSAL_DATA_FOR_REHYDRATION__" type="application/json">$scope</script>
                    """
                )
            )
        ).scrape(url)

        assertEquals("Scout, Suki & Stella (@scout2015) on TikTok", metadata.title)
        assertEquals("Scout, Suki & Stella", metadata.author)
        assertEquals("Scramble up ur name & I’ll try to guess it", metadata.description)
        assertEquals("https://cdn.example.com/cover.jpg", metadata.image)
        assertEquals("2020-05-14T15:34:56.000Z", metadata.date)
    }

    @Test
    fun `youtube strips the title suffix and picks the largest thumbnail that exists`() = runTest {
        val url = "https://www.youtube.com/watch?v=hQncT4Hswhw"
        val metadata = scraper(
            pages = mapOf(url to head("<title>Piano Solo - Calm Piano Music - YouTube</title>")),
            reachable = setOf("https://img.youtube.com/vi/hQncT4Hswhw/sddefault.jpg")
        ).scrape(url)

        assertEquals("Piano Solo - Calm Piano Music", metadata.title)
        assertEquals("https://img.youtube.com/vi/hQncT4Hswhw/sddefault.jpg", metadata.image)
        assertEquals("YouTube", metadata.publisher)
    }

    @Test
    fun `youtube shorts try the portrait thumbnail first`() = runTest {
        val url = "https://www.youtube.com/shorts/UE6J-XG6I4M"
        val metadata = scraper(
            pages = mapOf(url to head("<title>A short - YouTube</title>")),
            reachable = setOf(
                "https://img.youtube.com/vi/UE6J-XG6I4M/oar2.jpg",
                "https://img.youtube.com/vi/UE6J-XG6I4M/maxresdefault.jpg",
            )
        ).scrape(url)

        assertEquals("https://img.youtube.com/vi/UE6J-XG6I4M/oar2.jpg", metadata.image)
    }

    @Test
    fun `youtube falls back to og image when no thumbnail loads`() = runTest {
        val url = "https://www.youtube.com/watch?v=hQncT4Hswhw"
        val metadata = scraper(
            mapOf(url to head("""<meta property="og:image" content="https://i.ytimg.com/vi/hQncT4Hswhw/hq.jpg">"""))
        ).scrape(url)

        assertEquals("https://i.ytimg.com/vi/hQncT4Hswhw/hq.jpg", metadata.image)
    }

    @Test
    fun `without a page only url rules give values`() = runTest {
        val metadata = scraper(emptyMap()).scrape("https://x.com/verge/status/957")

        assertEquals("@verge on X", metadata.title)
        assertNull(metadata.description)
    }
}
