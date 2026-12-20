package com.mohannedabuhassira.metascraperlite.fields

import com.mohannedabuhassira.metascraperlite.clean.DateCleaner
import com.mohannedabuhassira.metascraperlite.testing.page
import com.mohannedabuhassira.metascraperlite.testing.passValuesThrough
import io.mockk.MockKAnnotations
import io.mockk.every
import io.mockk.impl.annotations.MockK
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DateRulesTest {
    @MockK
    private lateinit var dateCleaner: DateCleaner

    private lateinit var sut: DateRules

    @BeforeEach
    fun setUp() {
        MockKAnnotations.init(this)
        dateCleaner.passValuesThrough()
        sut = DateRules(dateCleaner)
    }

    @Test
    fun `the modified date wins over the published date`() {
        // given
        val page = page {
            property("article:published_time", "2026-12-01")
            property("article:modified_time", "2026-12-02")
        }

        // when
        val date = sut.date(page)

        // then
        assertEquals("2026-12-02", date)
    }

    @Test
    fun `falls back to the published date, then JSON-LD`() {
        // given
        val pages = listOf(
            "2026-12-01" to page { property("article:published_time", "2026-12-01") },
            "2025" to page { jsonLd("""{"datePublished": "2025"}""") },
        )

        // when
        val dates = pages.map { (_, page) -> sut.date(page) }

        // then
        assertEquals(pages.map { (expected, _) -> expected }, dates)
    }

    @Test
    fun `a date the cleaner can't read hands over to the next one`() {
        // given
        every { dateCleaner.date("yesterday") } returns null
        val page = page {
            property("article:published_time", "yesterday")
            meta("date", "2026-11-30")
        }

        // when
        val date = sut.date(page)

        // then
        assertEquals("2026-11-30", date)
    }

    @Test
    fun `a page without a date has none`() {
        // given
        val page = page { title("Only a title") }

        // when
        val date = sut.date(page)

        // then
        assertNull(date)
    }
}
