package com.mohannedabuhassira.linkpreview.scrape

import com.mohannedabuhassira.linkpreview.Metadata
import com.mohannedabuhassira.linkpreview.testing.HeadBuilder
import com.mohannedabuhassira.linkpreview.testing.PAGE_URL
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class MetadataExtractorTest {
    private val sut = MetadataExtractor(OkHttpClient())

    private fun head(url: String, lang: String? = null, head: HeadBuilder.() -> Unit): Document =
        Jsoup.parse(HeadBuilder().apply(head).html(lang), url)

    @Test
    fun `the site's rules win, and fields they leave empty come from the rules for every page`() = runTest {
        // given
        val head = head(SPOTIFY_TRACK) {
            property("og:title", "Never Gonna Give You Up - song and lyrics by Rick Astley | Spotify")
            property("og:description", "Rick Astley · Whenever You Need Somebody · Song · 1987")
            jsonLd("""{"name": "Never Gonna Give You Up"}""")
        }

        // when
        val metadata = sut.extract(SPOTIFY_TRACK, head)

        // then
        assertEquals("Never Gonna Give You Up", metadata.title)
        assertEquals("Rick Astley · Whenever You Need Somebody · Song · 1987", metadata.description)
    }

    @Test
    fun `a site that doesn't read the language gives none`() = runTest {
        // given
        val spotify = head(SPOTIFY_TRACK, lang = "en") { title("Song") }
        val other = head(PAGE_URL, lang = "en") { title("Story") }

        // when
        val languages = listOf(sut.extract(SPOTIFY_TRACK, spotify).language, sut.extract(PAGE_URL, other).language)

        // then
        assertEquals(listOf(null, "en"), languages)
    }

    @Test
    fun `without a page, only the url is read`() = runTest {
        // given
        val url = PAGE_URL

        // when
        val metadata = sut.extract(url, head = null)

        // then
        assertEquals(Metadata(url = PAGE_URL), metadata)
    }

    @Test
    fun `an invalid url is given back as it is`() = runTest {
        // given
        val url = "not a url"

        // when
        val metadata = sut.extract(url, head = null)

        // then
        assertEquals(Metadata(url = "not a url"), metadata)
    }

    private companion object {
        const val SPOTIFY_TRACK = "https://open.spotify.com/track/4PTG3Z6ehGkBFwjybzWkR8"
    }
}
