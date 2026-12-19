package com.mohannedabuhassira.metascraperlite.generic

import com.mohannedabuhassira.metascraperlite.Metadata
import com.mohannedabuhassira.metascraperlite.MetascraperLite
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import org.jsoup.Jsoup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GenericRulesTest {

    private val scraper = MetascraperLite(OkHttpClient())

    private suspend fun extract(html: String, url: String = "https://example.com/a?ref=x"): Metadata =
        scraper.extract(url, Jsoup.parse("<html><head>$html</head></html>", url))

    @Test
    fun `url prefers og url, then canonical, then the page url`() = runTest {
        assertEquals(
            "https://example.com/a",
            extract("""<meta property="og:url" content="/a"><link rel="canonical" href="https://example.com/b">""").url
        )
        assertEquals("https://example.com/b", extract("""<link rel="canonical" href="https://example.com/b">""").url)
        assertEquals("https://example.com/a?ref=x", extract("").url)
    }

    @Test
    fun `date tries modified, then published, then any date`() = runTest {
        val modifiedAndPublished = extract(
            """
            <meta property="article:published_time" content="2026-12-01T10:00:00+02:00">
            <meta property="article:modified_time" content="2026-12-02">
            """
        )
        assertEquals("2026-12-02T00:00:00.000Z", modifiedAndPublished.date)

        val published = extract("""<meta property="article:published_time" content="2026-12-01T10:00:00.5+02:00">""")
        assertEquals("2026-12-01T08:00:00.500Z", published.date)

        val jsonLd = extract("""<script type="application/ld+json">{"datePublished":"2025"}</script>""")
        assertEquals("2025-01-01T00:00:00.000Z", jsonLd.date)

        assertNull(extract("""<meta name="date" content="3 hours ago">""").date)
    }

    @Test
    fun `author reads JSON-LD names, meta author and twitter creator`() = runTest {
        val twoAuthors = extract(
            """<script type="application/ld+json">{"@type":"NewsArticle","author":[{"name":"Ada Lovelace"},{"name":"Alan Turing"}]}</script>"""
        )
        assertEquals("Ada Lovelace and Alan Turing", twoAuthors.author)

        assertEquals("Jane Doe", extract("""<meta name="author" content="By Jane Doe">""").author)
        assertEquals("verge", extract("""<meta name="twitter:creator" content="@verge">""").author)
    }

    @Test
    fun `logo reads og logo, or a square JSON-LD logo`() = runTest {
        assertEquals("https://example.com/logo.png", extract("""<meta property="og:logo" content="/logo.png">""").logo)

        val square = extract(
            """<script type="application/ld+json">{"publisher":{"logo":{"url":"https://cdn.example.com/l.png","width":60,"height":60}}}</script>"""
        )
        assertEquals("https://cdn.example.com/l.png", square.logo)

        val wide = extract(
            """<script type="application/ld+json">{"publisher":{"logo":{"url":"https://cdn.example.com/l.png","width":600,"height":60}}}</script>"""
        )
        assertNull(wide.logo)
    }

    @Test
    fun `lang reads og locale, ISO 639-3 codes and the html lang`() = runTest {
        assertEquals("en", extract("""<meta property="og:locale" content="en_US">""").lang)
        assertEquals("he", extract("""<meta itemprop="inLanguage" content="heb">""").lang)

        val htmlLang = scraper.extract("https://example.com/", Jsoup.parse("<html lang=\"fr-CA\"><head></head></html>", "https://example.com/"))
        assertEquals("fr", htmlLang.lang)

        assertNull(extract("""<meta property="og:locale" content="xx_XX">""").lang)
    }

    @Test
    fun `publisher falls back to the part of the title after its last separator`() = runTest {
        assertEquals("Example News", extract("<title>Big story | World - Example News</title>").publisher)
    }
}
