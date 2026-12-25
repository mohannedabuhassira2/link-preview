package com.mohannedabuhassira.linkpreview.fields.text

import com.mohannedabuhassira.linkpreview.clean.text.TextCleaner
import com.mohannedabuhassira.linkpreview.testing.page
import com.mohannedabuhassira.linkpreview.testing.passValuesThrough
import io.mockk.MockKAnnotations
import io.mockk.impl.annotations.MockK
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PublisherRulesTest {
    @MockK
    private lateinit var textCleaner: TextCleaner

    private lateinit var sut: PublisherRules

    @BeforeEach
    fun setUp() {
        MockKAnnotations.init(this)
        textCleaner.passValuesThrough()
        sut = PublisherRules(textCleaner)
    }

    @Test
    fun `the JSON-LD publisher wins over the site name and app names`() {
        // given
        val page = page {
            property("al:ios:app_name", "BBC: World News & Stories")
            property("og:site_name", "BBC")
            jsonLd("""{"@type": "WebPage", "publisher": {"@type": "Organization", "name": "BBC News"}}""")
        }

        // when
        val publisher = sut.publisher(page)

        // then
        assertEquals("BBC News", publisher)
    }

    @Test
    fun `falls back to the og site name`() {
        // given
        val page = page { property("og:site_name", "The Verge") }

        // when
        val publisher = sut.publisher(page)

        // then
        assertEquals("The Verge", publisher)
    }

    @Test
    fun `falls back to the part of the title after its last separator`() {
        // given
        val page = page { title("Big story | World - Example News") }

        // when
        val publisher = sut.publisher(page)

        // then
        assertEquals("Example News", publisher)
    }

    @Test
    fun `dashes, dots and bullets with spaces around them separate the title too`() {
        // given
        val titles = listOf("Big story — Example", "Big story – Example", "Repo · Example", "Story • Example")

        // when
        val publishers = titles.map { title -> sut.publisher(page { title(title) }) }

        // then
        assertEquals(List(titles.size) { "Example" }, publishers)
    }

    @Test
    fun `a dash inside a word doesn't separate the title`() {
        // given
        val page = page { title("Wi-Fi tips") }

        // when
        val publisher = sut.publisher(page)

        // then
        assertNull(publisher)
    }

    @Test
    fun `a title without a separator gives no publisher`() {
        // given
        val page = page { title("Big story") }

        // when
        val publisher = sut.publisher(page)

        // then
        assertNull(publisher)
    }

    @Test
    fun `a declared site name is kept even when it isn't the domain`() {
        // given
        val page = page(url = "https://www.nytimes.com/2026/12/20/world/story.html") {
            property("og:site_name", "The New York Times")
        }

        // when
        val publisher = sut.publisher(page)

        // then
        assertEquals("The New York Times", publisher)
    }

    @Test
    fun `a guessed name that doesn't name the site gives no publisher`() {
        // given
        val page = page(url = "https://www.example.com/post") { title("Big story | Read more") }

        // when
        val publisher = sut.publisher(page)

        // then
        assertNull(publisher)
    }

    @Test
    fun `a guessed name is checked against the registered domain, not the host`() {
        // given
        val titles = mapOf(
            "https://www.bbc.co.uk/news/1" to "Big story - BBC News",
            "https://developer.android.com/guide" to "Guide | Android Developers",
            "https://news.example.co.uk/post" to "Big story | Example",
        )

        // when
        val publishers = titles.mapValues { (url, title) -> sut.publisher(page(url = url) { title(title) }) }

        // then
        assertEquals(
            mapOf(
                "https://www.bbc.co.uk/news/1" to "BBC News",
                "https://developer.android.com/guide" to "Android Developers",
                "https://news.example.co.uk/post" to "Example",
            ),
            publishers
        )
    }

    @Test
    fun `a short domain name must be the whole guessed name`() {
        // given
        val titles = listOf("Post | X", "Post | Excellent")

        // when
        val publishers = titles.map { sut.publisher(page(url = "https://x.com/user/status/1") { title(it) }) }

        // then
        assertEquals(listOf("X", null), publishers)
    }

    @Test
    fun `a host without a registered domain keeps any guessed name`() {
        // given
        val page = page(url = "http://192.168.1.10/post") { title("Big story | Home Server") }

        // when
        val publisher = sut.publisher(page)

        // then
        assertEquals("Home Server", publisher)
    }
}
