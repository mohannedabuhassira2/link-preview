package com.mohannedabuhassira.linkpreview.sites

import com.mohannedabuhassira.linkpreview.clean.text.TextCleaner
import com.mohannedabuhassira.linkpreview.testing.page
import com.mohannedabuhassira.linkpreview.testing.passValuesThrough
import io.mockk.MockKAnnotations
import io.mockk.impl.annotations.MockK
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class SpotifyRulesTest {
    @MockK
    private lateinit var textCleaner: TextCleaner

    private lateinit var sut: SpotifyRules

    @BeforeEach
    fun setUp() {
        MockKAnnotations.init(this)
        textCleaner.passValuesThrough()
        sut = SpotifyRules(textCleaner)
    }

    @Test
    fun `handles spotify links and its short links only`() {
        // given
        val urls = listOf(
            "https://open.spotify.com/track/abc",
            "https://spotify.link/abc",
            "https://example.com/track/abc",
        )

        // when
        val handled = urls.map { sut.test(it.toHttpUrl()) }

        // then
        assertEquals(listOf(true, true, false), handled)
    }

    @Test
    fun `the title is the json-ld name, without the og title's wording around it`() {
        // given
        val page = page("https://open.spotify.com/album/abc") {
            property("og:title", "Listen to Morning Songs - Album by Jane Doe | Spotify")
            jsonLd("""{"@type":"MusicAlbum","name":"Morning Songs"}""")
        }

        // when
        val title = sut.title(page)

        // then
        assertEquals("Morning Songs", title)
    }

    @Test
    fun `a track's author starts its og description`() {
        // given
        val page = page("https://open.spotify.com/track/abc") {
            property("og:description", "Jane Doe · Morning Songs · Song · 2020")
        }

        // when
        val author = sut.author(page)
        val description = sut.description(page)

        // then
        assertEquals("Jane Doe", author)
        assertEquals("Jane Doe · Morning Songs · Song · 2020", description)
    }

    @Test
    fun `a link with a locale reads its kind after it`() {
        // given
        val page = page("https://open.spotify.com/intl-de/album/abc") {
            property("og:description", "Jane Doe · Album · 2020 · 10 songs")
        }

        // when
        val author = sut.author(page)

        // then
        assertEquals("Jane Doe", author)
    }

    @Test
    fun `an episode has its show as author and og description as description`() {
        // given
        val page = page("https://open.spotify.com/episode/abc") {
            property("og:description", "Morning Talk · Episode")
            meta("description", "Listen to this episode from Morning Talk on Spotify. We talk about breakfast.")
        }

        // when
        val author = sut.author(page)
        val description = sut.description(page)

        // then
        assertEquals("Morning Talk", author)
        assertEquals("Morning Talk · Episode", description)
    }

    @Test
    fun `og description keeps only what follows its listen on spotify`() {
        // given
        val page = page("https://open.spotify.com/track/abc") {
            property("og:description", "Listen to Morning Songs on Spotify. Jane Doe · Song · 2020")
        }

        // when
        val description = sut.description(page)

        // then
        assertEquals("Jane Doe · Song · 2020", description)
    }

    @Test
    fun `an episode without og description has its description's summary`() {
        // given
        val page = page("https://open.spotify.com/episode/abc") {
            meta("description", "Listen to this episode from Morning Talk on Spotify. We talk about breakfast.")
        }

        // when
        val description = sut.description(page)

        // then
        assertEquals("We talk about breakfast.", description)
    }

    @Test
    fun `the json-ld publisher is the author before anything else`() {
        // given
        val page = page("https://open.spotify.com/show/abc") {
            jsonLd("""{"@type":"PodcastSeries","name":"Morning Talk","publisher":"Morning Media",
                "author":{"@type":"Person","name":"Jane Doe"}}""")
        }

        // when
        val author = sut.author(page)

        // then
        assertEquals("Morning Media", author)
    }

    @Test
    fun `a show without a publisher has its json-ld author`() {
        // given
        val page = page("https://open.spotify.com/show/abc") {
            jsonLd("""{"@type":"PodcastSeries","name":"Morning Talk","author":{"@type":"Person","name":"Jane Doe"}}""")
        }

        // when
        val author = sut.author(page)

        // then
        assertEquals("Jane Doe", author)
    }

    @Test
    fun `a playlist's author is the name in its title`() {
        // given
        val page = page("https://open.spotify.com/playlist/abc") {
            title("Morning Mix - playlist by jane.doe | Spotify")
        }

        // when
        val author = sut.author(page)

        // then
        assertEquals("jane.doe", author)
    }

    @Test
    fun `a playlist made by spotify has no author`() {
        // given
        val page = page("https://open.spotify.com/playlist/abc") {
            title("Morning Mix | Spotify Playlist")
        }

        // when
        val author = sut.author(page)

        // then
        assertNull(author)
    }

    @Test
    fun `an artist is its own author`() {
        // given
        val page = page("https://open.spotify.com/artist/abc") {
            jsonLd("""{"@type":"MusicGroup","name":"Jane Doe"}""")
        }

        // when
        val author = sut.author(page)

        // then
        assertEquals("Jane Doe", author)
    }

    @Test
    fun `a description escaped twice is decoded`() {
        // given
        val page = page("https://open.spotify.com/playlist/abc") {
            property("og:description", "Songs 1 &amp; 2 &#x2F; more")
        }

        // when
        val description = sut.description(page)

        // then
        assertEquals("Songs 1 & 2 / more", description)
    }

    @Test
    fun `other spotify pages have no author`() {
        // given
        val page = page("https://open.spotify.com/") {
            property("og:description", "Spotify is a digital music service · Listen now")
        }

        // when
        val author = sut.author(page)

        // then
        assertNull(author)
    }

    @Test
    fun `the site name is spotify and the page's language is ignored`() {
        // given
        val page = page("https://open.spotify.com/track/abc")

        // when
        val siteName = sut.siteName(page)

        // then
        assertEquals("Spotify", siteName)
        assertFalse(sut.readsLanguage)
    }
}
