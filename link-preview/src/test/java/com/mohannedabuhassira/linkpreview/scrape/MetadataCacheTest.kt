package com.mohannedabuhassira.linkpreview.scrape

import com.mohannedabuhassira.linkpreview.Metadata
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.hours
import kotlin.time.TestTimeSource

@OptIn(ExperimentalCoroutinesApi::class)
class MetadataCacheTest {
    private lateinit var scrape: suspend () -> Metadata

    private val timeSource = TestTimeSource()

    private lateinit var sut: MetadataCache

    @BeforeEach
    fun setUp() {
        scrape = mockk()
        coEvery { scrape() } returns ROBOTS
        sut = MetadataCache(maxSize = 2, logger = mockk(relaxed = true), expireAfterAccess = 24.hours, timeSource = timeSource)
    }

    @Test
    fun `a url is scraped once, then its metadata is kept`() = runTest {
        // given
        sut.getOrScrape(URL, scrape)

        // when
        val metadata = sut.getOrScrape(URL, scrape)

        // then
        assertEquals(ROBOTS, metadata)
        coVerify(exactly = 1) { scrape() }
    }

    @Test
    fun `metadata without a title isn't kept, so the url is scraped again`() = runTest {
        // given
        coEvery { scrape() } returns Metadata(url = URL)
        sut.getOrScrape(URL, scrape)

        // when
        sut.getOrScrape(URL, scrape)

        // then
        coVerify(exactly = 2) { scrape() }
    }

    @Test
    fun `the least recently used url is dropped once the cache is full`() = runTest {
        // given
        sut.getOrScrape(URL, scrape)
        sut.getOrScrape(OTHER_URL, scrape)
        sut.getOrScrape(URL, scrape)
        sut.getOrScrape(THIRD_URL, scrape)

        // when
        sut.getOrScrape(URL, scrape)
        sut.getOrScrape(OTHER_URL, scrape)

        // then
        coVerify(exactly = 4) { scrape() }
    }

    @Test
    fun `metadata unused for a day is scraped again`() = runTest {
        // given
        sut.getOrScrape(URL, scrape)
        timeSource += 23.hours
        sut.getOrScrape(URL, scrape)
        timeSource += 24.hours

        // when
        sut.getOrScrape(URL, scrape)

        // then
        coVerify(exactly = 2) { scrape() }
    }

    @Test
    fun `calls for a url that's being scraped wait for that scrape`() = runTest {
        // given
        val page = CompletableDeferred<Metadata>()
        coEvery { scrape() } coAnswers { page.await() }
        val calls = List(3) { async { sut.getOrScrape(URL, scrape) } }
        runCurrent()

        // when
        page.complete(ROBOTS)

        // then
        assertEquals(List(3) { ROBOTS }, calls.awaitAll())
        coVerify(exactly = 1) { scrape() }
    }

    @Test
    fun `a size of 0 keeps nothing and shares no scrape`() = runTest {
        // given
        val page = CompletableDeferred<Metadata>()
        coEvery { scrape() } coAnswers { page.await() }
        val sut = MetadataCache(maxSize = 0, logger = mockk(relaxed = true))
        val calls = List(2) { async { sut.getOrScrape(URL, scrape) } }
        runCurrent()

        // when
        page.complete(ROBOTS)
        calls.awaitAll()
        sut.getOrScrape(URL, scrape)

        // then
        coVerify(exactly = 3) { scrape() }
    }

    @Test
    fun `a call waiting on a canceled scrape scrapes again`() = runTest {
        // given
        val firstPage = CompletableDeferred<Metadata>()
        coEvery { scrape() } coAnswers { firstPage.await() } coAndThen { ROBOTS }
        val first = async { sut.getOrScrape(URL, scrape) }
        runCurrent()
        val waiting = async { sut.getOrScrape(URL, scrape) }
        runCurrent()

        // when
        first.cancel()

        // then
        assertEquals(ROBOTS, waiting.await())
        coVerify(exactly = 2) { scrape() }
    }

    private companion object {
        const val URL = "https://www.example.com/robots"
        const val OTHER_URL = "https://www.example.com/other"
        const val THIRD_URL = "https://www.example.com/third"
        val ROBOTS = Metadata(url = URL, title = "Robots")
    }
}
