package com.mohannedabuhassira.linkpreview.sites

import com.mohannedabuhassira.linkpreview.clean.TextCleaner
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

class FacebookRulesTest {
    @MockK
    private lateinit var textCleaner: TextCleaner

    private lateinit var sut: FacebookRules

    @BeforeEach
    fun setUp() {
        MockKAnnotations.init(this)
        textCleaner.passValuesThrough()
        sut = FacebookRules(textCleaner)
    }

    @Test
    fun `handles facebook links and its short links only`() {
        // given
        val urls = listOf(
            "https://www.facebook.com/SpaceAgency",
            "https://m.facebook.com/SpaceAgency",
            "https://fb.watch/AbCdEf/",
            "https://fb.me/SpaceAgency",
            "https://example.com/SpaceAgency",
        )

        // when
        val handled = urls.map { sut.test(it.toHttpUrl()) }

        // then
        assertEquals(listOf(true, true, true, true, false), handled)
    }

    @Test
    fun `a post's author is its og title`() {
        // given
        val page = page("https://www.facebook.com/jane.doe/posts/123/") {
            property("og:title", "Jane Doe")
            property("og:description", "Out for a walk - the weather is great")
        }

        // when
        val author = sut.author(page)
        val title = sut.title(page)

        // then
        assertEquals("Jane Doe", author)
        assertEquals("Jane Doe on Facebook", title)
    }

    @Test
    fun `a post shared by its permalink is read from its og url`() {
        // given
        val page = page("https://www.facebook.com/permalink.php?story_fbid=abc&id=1") {
            property("og:title", "Jane Doe")
            property("og:url", "https://www.facebook.com/1/posts/123/")
        }

        // when
        val author = sut.author(page)

        // then
        assertEquals("Jane Doe", author)
    }

    @Test
    fun `a reel's author is the name after its counts and caption`() {
        // given
        val page = page("https://www.facebook.com/reel/123/") {
            property("og:title", "1.3M views · 41K reactions | Two | parts of a caption | Space Agency - Science Team")
        }

        // when
        val author = sut.author(page)
        val title = sut.title(page)

        // then
        assertEquals("Space Agency - Science Team", author)
        assertEquals("Space Agency - Science Team on Facebook", title)
    }

    @Test
    fun `a video's counts are recognised in any language`() {
        // given
        val page = page("https://www.facebook.com/SpaceAgency/videos/launch/123/") {
            property("og:title", "7.175 Aufrufe · 517 Reaktionen | Launch day | Space Agency")
        }

        // when
        val author = sut.author(page)

        // then
        assertEquals("Space Agency", author)
    }

    @Test
    fun `a video title without counts gives no author`() {
        // given
        val page = page("https://www.facebook.com/reel/123/") {
            property("og:title", "Launch day | Space Agency")
        }

        // when
        val author = sut.author(page)

        // then
        assertNull(author)
    }

    @Test
    fun `a photo's author is the name before its caption, even when the name has a dash`() {
        // given
        val page = page("https://www.facebook.com/SpaceAgency/photos/a.1/123/") {
            property("og:title", "Space Agency - Science Team - New posters   of our telescopes are out")
            property("og:description", "New posters \n of our telescopes are out, with more to come")
        }

        // when
        val author = sut.author(page)

        // then
        assertEquals("Space Agency - Science Team", author)
    }

    @Test
    fun `a photo whose caption isn't in its title gives no author`() {
        // given
        val page = page("https://www.facebook.com/photo/?fbid=123") {
            property("og:title", "Space Agency - Something else")
            property("og:description", "A caption")
        }

        // when
        val author = sut.author(page)

        // then
        assertNull(author)
    }

    @Test
    fun `a profile's author is its name and its description drops the name`() {
        // given
        val page = page("https://www.facebook.com/SpaceAgency/") {
            property("og:title", "Space Agency - Science Team")
            property("og:description", "Space Agency - Science Team. 1,234 followers · 56 talking about this. We explore.")
        }

        // when
        val author = sut.author(page)
        val description = sut.description(page)

        // then
        assertEquals("Space Agency - Science Team", author)
        assertEquals("1,234 followers · 56 talking about this. We explore.", description)
    }

    @Test
    fun `a profile tab is read from its og url`() {
        // given
        val page = page("https://www.facebook.com/SpaceAgency/photos/") {
            property("og:title", "Space Agency")
            property("og:description", "Space Agency. 1,234 followers · 56 talking about this.")
            property("og:url", "https://www.facebook.com/SpaceAgency/")
        }

        // when
        val author = sut.author(page)

        // then
        assertEquals("Space Agency", author)
    }

    @Test
    fun `an event keeps the rules for every page`() {
        // given
        val page = page("https://www.facebook.com/events/123/") {
            property("og:title", "Night Market")
            property("og:description", "Night Market. Party event in Toronto by Jane Doe")
        }

        // when
        val title = sut.title(page)
        val author = sut.author(page)
        val description = sut.description(page)

        // then
        assertNull(title)
        assertNull(author)
        assertNull(description)
    }

    @Test
    fun `a page behind the login wall keeps the rules for every page`() {
        // given
        val page = page("https://www.facebook.com/SpaceAgency/posts/123/") {
            title("Facebook")
        }

        // when
        val title = sut.title(page)
        val author = sut.author(page)

        // then
        assertNull(title)
        assertNull(author)
    }

    @Test
    fun `the publisher is always Facebook and the page's language isn't read`() {
        // given
        val page = page("https://www.facebook.com/events/123/")

        // when
        val publisher = sut.publisher(page)

        // then
        assertEquals("Facebook", publisher)
        assertFalse(sut.readsLang)
    }
}
