package com.mohannedabuhassira.linkpreview.sites

import com.mohannedabuhassira.linkpreview.clean.text.TextCleaner
import com.mohannedabuhassira.linkpreview.fetch.ping.ReachabilityChecker
import com.mohannedabuhassira.linkpreview.testing.page
import com.mohannedabuhassira.linkpreview.testing.passValuesThrough
import io.mockk.MockKAnnotations
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.impl.annotations.MockK
import io.mockk.impl.annotations.RelaxedMockK
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class YouTubeRulesTest {
    /** Every check fails, so no thumbnail loads unless a test says so. */
    @RelaxedMockK
    private lateinit var reachabilityChecker: ReachabilityChecker

    @MockK
    private lateinit var videoIdParser: YouTubeVideoIdParser

    @MockK
    private lateinit var textCleaner: TextCleaner

    private lateinit var sut: YouTubeRules

    @BeforeEach
    fun setUp() {
        MockKAnnotations.init(this)
        textCleaner.passValuesThrough()
        sut = YouTubeRules(reachabilityChecker, textCleaner, videoIdParser)
    }

    @Test
    fun `a video's title loses the YouTube suffix`() {
        // given
        val page = page("https://www.youtube.com/watch?v=hQncT4Hswhw") {
            title("Piano Solo - Calm Piano Music - YouTube")
        }

        // when
        val title = sut.title(page)

        // then
        assertEquals("Piano Solo - Calm Piano Music", title)
    }

    @Test
    fun `a page whose title is only the YouTube suffix leaves its title to the rules for every page`() {
        // given
        every { textCleaner.title("") } returns null
        val page = page("https://www.youtube.com/@NASA") {
            title(" - YouTube")
            property("og:title", "NASA")
        }

        // when
        val title = sut.title(page)

        // then
        assertNull(title)
        verify { textCleaner.title("") }
    }

    @Test
    fun `a video gets the largest thumbnail that loads`() = runTest {
        // given
        every { videoIdParser.parse("https://www.youtube.com/watch?v=hQncT4Hswhw") } returns "hQncT4Hswhw"
        coEvery { reachabilityChecker.isReachable("https://img.youtube.com/vi/hQncT4Hswhw/sddefault.jpg") } returns true
        coEvery { reachabilityChecker.isReachable("https://img.youtube.com/vi/hQncT4Hswhw/hqdefault.jpg") } returns true

        // given
        val page = page("https://www.youtube.com/watch?v=hQncT4Hswhw")

        // when
        val image = sut.imageUrl(page)

        // then
        assertEquals("https://img.youtube.com/vi/hQncT4Hswhw/sddefault.jpg", image)
    }

    @Test
    fun `a short tries the portrait thumbnail first`() = runTest {
        // given
        every { videoIdParser.parse("https://www.youtube.com/shorts/UE6J-XG6I4M") } returns "UE6J-XG6I4M"
        coEvery { reachabilityChecker.isReachable("https://img.youtube.com/vi/UE6J-XG6I4M/oar2.jpg") } returns true
        coEvery { reachabilityChecker.isReachable("https://img.youtube.com/vi/UE6J-XG6I4M/maxresdefault.jpg") } returns true

        // given
        val page = page("https://www.youtube.com/shorts/UE6J-XG6I4M")

        // when
        val image = sut.imageUrl(page)

        // then
        assertEquals("https://img.youtube.com/vi/UE6J-XG6I4M/oar2.jpg", image)
    }

    @Test
    fun `a video whose thumbnails don't load has no image`() = runTest {
        // given
        every { videoIdParser.parse("https://www.youtube.com/watch?v=hQncT4Hswhw") } returns "hQncT4Hswhw"
        val page = page("https://www.youtube.com/watch?v=hQncT4Hswhw")

        // when
        val image = sut.imageUrl(page)

        // then
        assertNull(image)
    }

    @Test
    fun `a page that isn't a video checks no thumbnails`() = runTest {
        // given
        every { videoIdParser.parse("https://www.youtube.com/@HALIDONMUSIC") } returns null
        val page = page("https://www.youtube.com/@HALIDONMUSIC")

        // when
        val image = sut.imageUrl(page)

        // then
        assertNull(image)
        coVerify(exactly = 0) { reachabilityChecker.isReachable(any()) }
    }
}
