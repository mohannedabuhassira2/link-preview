package com.mohannedabuhassira.metascraperlite.sites

import com.mohannedabuhassira.metascraperlite.clean.ImageUrlCleaner
import com.mohannedabuhassira.metascraperlite.clean.TextCleaner
import com.mohannedabuhassira.metascraperlite.testing.page
import com.mohannedabuhassira.metascraperlite.testing.passValuesThrough
import io.mockk.MockKAnnotations
import io.mockk.impl.annotations.MockK
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class RedditRulesTest {
    @MockK
    private lateinit var textCleaner: TextCleaner

    @MockK
    private lateinit var imageUrlCleaner: ImageUrlCleaner

    private lateinit var sut: RedditRules

    @BeforeEach
    fun setUp() {
        MockKAnnotations.init(this)
        textCleaner.passValuesThrough()
        imageUrlCleaner.passValuesThrough()
        sut = RedditRules(textCleaner, imageUrlCleaner)
    }

    private val postPage = page("https://www.reddit.com/r/whatisit/comments/abc/found/") {
        title("Found at a cloth swap party – what is it? : r/whatisit")
        property("og:title", "From the whatisit community on Reddit: Found at a cloth swap party")
        property("og:description", "Explore this post and more from the whatisit community")
        meta("description", "24K votes, 728 comments. Hey, this was found")
        property("og:image", "https://preview.redd.it/found.jpg")
    }

    @Test
    fun `a post's title is the document title, not the generic og title`() {
        // given
        val page = postPage

        // when
        val title = sut.title(page)

        // then
        assertEquals("Found at a cloth swap party – what is it? : r/whatisit", title)
    }

    @Test
    fun `a post's description is the meta description, not the generic og description`() {
        // given
        val page = postPage

        // when
        val description = sut.description(page)

        // then
        assertEquals("24K votes, 728 comments. Hey, this was found", description)
    }

    @Test
    fun `a post's image is its og image`() = runTest {
        // given
        val page = postPage

        // when
        val image = sut.image(page)

        // then
        assertEquals("https://preview.redd.it/found.jpg", image)
    }
}
