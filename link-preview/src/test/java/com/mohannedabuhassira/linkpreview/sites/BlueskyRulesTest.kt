package com.mohannedabuhassira.linkpreview.sites

import com.mohannedabuhassira.linkpreview.clean.DateCleaner
import com.mohannedabuhassira.linkpreview.clean.ImageUrlCleaner
import com.mohannedabuhassira.linkpreview.clean.TextCleaner
import com.mohannedabuhassira.linkpreview.testing.page
import com.mohannedabuhassira.linkpreview.testing.passValuesThrough
import io.mockk.MockKAnnotations
import io.mockk.impl.annotations.MockK
import kotlinx.coroutines.test.runTest
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BlueskyRulesTest {
    @MockK
    private lateinit var textCleaner: TextCleaner

    @MockK
    private lateinit var dateCleaner: DateCleaner

    @MockK
    private lateinit var imageUrlCleaner: ImageUrlCleaner

    private lateinit var sut: BlueskyRules

    @BeforeEach
    fun setUp() {
        MockKAnnotations.init(this)
        textCleaner.passValuesThrough()
        dateCleaner.passValuesThrough()
        imageUrlCleaner.passValuesThrough()
        sut = BlueskyRules(textCleaner, dateCleaner, imageUrlCleaner)
    }

    @Test
    fun `handles bluesky links only`() {
        // given
        val urls = listOf(
            "https://bsky.app/profile/jane.example.com/post/abc",
            "https://bsky.app/profile/jane.example.com",
            "https://example.com/profile/jane.example.com",
        )

        // when
        val handled = urls.map { sut.test(it.toHttpUrl()) }

        // then
        assertEquals(listOf(true, true, false), handled)
    }

    @Test
    fun `a post's author and image come from its json-ld`() = runTest {
        // given
        val page = page(POST_URL) {
            property("og:image", "https://cdn.example.com/avatar.jpg")
            jsonLd(
                """{"@type":"WebPage","mainEntity":{"@type":"DiscussionForumPosting",
                "author":{"@type":"Person","name":"Jane Doe"},
                "image":["https://cdn.example.com/photo-1.jpg","https://cdn.example.com/photo-2.jpg"]}}"""
            )
        }

        // when
        val author = sut.author(page)
        val image = sut.image(page)

        // then
        assertEquals("Jane Doe", author)
        assertEquals("https://cdn.example.com/photo-1.jpg", image)
    }

    @Test
    fun `a post without images has its og image`() = runTest {
        // given
        val page = page(POST_URL) {
            property("og:image", "https://cdn.example.com/avatar.jpg")
            jsonLd("""{"@type":"WebPage","mainEntity":{"@type":"DiscussionForumPosting","text":"Hello"}}""")
        }

        // when
        val image = sut.image(page)
        val date = sut.date(page)

        // then
        assertEquals("https://cdn.example.com/avatar.jpg", image)
        assertNull(date)
    }

    @Test
    fun `a profile has its person's name and avatar and the date it was created`() = runTest {
        // given
        val page = page(PROFILE_URL) {
            jsonLd(
                """{"@type":"ProfilePage","dateCreated":"2023-04-12T04:53:57.057Z",
                "mainEntity":{"@type":"Person","name":"Jane Doe","image":"https://cdn.example.com/avatar.jpg"},
                "hasPart":[{"@type":"DiscussionForumPosting","datePublished":"2026-12-18T18:27:28.952Z"}]}"""
            )
        }

        // when
        val author = sut.author(page)
        val image = sut.image(page)
        val date = sut.date(page)

        // then
        assertEquals("Jane Doe", author)
        assertEquals("https://cdn.example.com/avatar.jpg", image)
        assertEquals("2023-04-12T04:53:57.057Z", date)
    }

    @Test
    fun `a page without json-ld or og image leaves every field to the rules for every page`() = runTest {
        // given
        val page = page(POST_URL) {
            property("og:title", "Jane Doe (@jane.example.com)")
        }

        // when
        val author = sut.author(page)
        val image = sut.image(page)
        val date = sut.date(page)

        // then
        assertNull(author)
        assertNull(image)
        assertNull(date)
    }

    @Test
    fun `the publisher is bluesky`() {
        // given
        val page = page(POST_URL)

        // when
        val publisher = sut.publisher(page)

        // then
        assertEquals("Bluesky", publisher)
    }

    private companion object {
        const val POST_URL = "https://bsky.app/profile/jane.example.com/post/abc"
        const val PROFILE_URL = "https://bsky.app/profile/jane.example.com"
    }
}
