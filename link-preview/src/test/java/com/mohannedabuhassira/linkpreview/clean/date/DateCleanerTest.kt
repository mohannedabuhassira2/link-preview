package com.mohannedabuhassira.linkpreview.clean.date

import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class DateCleanerTest {
    private lateinit var sut: DateCleaner

    @BeforeEach
    fun setUp() {
        sut = DateCleaner()
    }

    @Test
    fun `iso dates become utc iso strings`() {
        // given
        val expected = mapOf(
            "2026-12-01T10:00:00+02:00" to "2026-12-01T08:00:00.000Z",
            "2026-12-01T10:00:00.5+02:00" to "2026-12-01T08:00:00.500Z",
            "2026-12-01T10:00Z" to "2026-12-01T10:00:00.000Z",
            "2026-12-02" to "2026-12-02T00:00:00.000Z",
            " 2026-12-02 " to "2026-12-02T00:00:00.000Z",
            "2026-12-01t10:00:00z" to "2026-12-01T10:00:00.000Z",
        )

        // when
        val dates = expected.keys.associateWith(sut::date)

        // then
        assertEquals(expected, dates)
    }

    @Test
    fun `a date and time without an offset is read as utc`() {
        // given
        val value = "2026-12-01T10:00:00"

        // when
        val date = sut.date(value)

        // then
        assertEquals("2026-12-01T10:00:00.000Z", date)
    }

    @Test
    fun `a year alone is its first day`() {
        // given
        val value = "2025"

        // when
        val date = sut.date(value)

        // then
        assertEquals("2025-01-01T00:00:00.000Z", date)
    }

    @Test
    fun `anything else is rejected`() {
        // given
        val values = listOf(
            "",
            "3 hours ago",
            "December 1st",
            "12/01/2026",
            "2026-13-40",
            "20255",
        )

        // when
        val dates = values.associateWith(sut::date)

        // then
        assertEquals(values.associateWith { null }, dates)
    }
}
