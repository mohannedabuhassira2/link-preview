package com.mohannedabuhassira.linkpreview.clean.text

import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class TextCleanerTest {
    private lateinit var sut: TextCleaner

    @BeforeEach
    fun setUp() {
        sut = TextCleaner()
    }

    @Test
    fun `titles have their whitespace collapsed and keep quotes as written`() {
        // given
        val expected = mapOf(
            "  Robots \n  are\there " to "Robots are here",
            "\"Quoted\" and 'single' title" to "\"Quoted\" and 'single' title",
        )

        // when
        val titles = expected.keys.associateWith(sut::title)

        // then
        assertEquals(expected, titles)
    }

    @Test
    fun `blank text is rejected`() {
        // given
        val blanks = listOf("", "   ", "\n\t")

        // when
        val cleaned = blanks.flatMap { blank ->
            listOf(
                sut.title(blank),
                sut.description(blank),
                sut.siteName(blank),
                sut.author(blank),
            )
        }

        // then
        assertEquals(List(cleaned.size) { null }, cleaned)
    }

    @Test
    fun `descriptions lose a location prefix and end with an ellipsis instead of dots`() {
        // given
        val expected = mapOf(
            "LONDON — Robots arrived today." to "Robots arrived today.",
            "Hey, this was found..." to "Hey, this was found…",
        )

        // when
        val descriptions = expected.keys.associateWith(sut::description)

        // then
        assertEquals(expected, descriptions)
    }

    @Test
    fun `descriptions that are only dots are rejected`() {
        // given
        val values = listOf("...", " … ", ".....")

        // when
        val descriptions = values.associateWith(sut::description)

        // then
        assertEquals(values.associateWith { null }, descriptions)
    }

    @Test
    fun `authors lose a by or at prefix`() {
        // given
        val expected = mapOf(
            "By Jane Doe" to "Jane Doe",
            "  by   Jane   Doe" to "Jane Doe",
            "@verge" to "verge",
            "@ verge" to "verge",
        )

        // when
        val authors = expected.keys.associateWith(sut::author)

        // then
        assertEquals(expected, authors)
    }

    @Test
    fun `authors keep an at sign that isn't at the start`() {
        // given
        val expected = mapOf(
            "jane@example.com" to "jane@example.com",
            "Jane Doe @ The Verge" to "Jane Doe @ The Verge",
        )

        // when
        val authors = expected.keys.associateWith(sut::author)

        // then
        assertEquals(expected, authors)
    }

    @Test
    fun `authors are checked once their whitespace is collapsed`() {
        // given
        val expected = mapOf(
            " https://example.com/jane" to null,
            "a".repeat(120) + " ".repeat(20) to "a".repeat(120),
        )

        // when
        val authors = expected.keys.associateWith(sut::author)

        // then
        assertEquals(expected, authors)
    }

    @Test
    fun `authors that are links or too long are rejected`() {
        // given
        val values = listOf("https://example.com/jane", "www.example.com", "a".repeat(129))

        // when
        val authors = values.associateWith(sut::author)

        // then
        assertEquals(values.associateWith { null }, authors)
    }

    @Test
    fun `languages become two-letter codes`() {
        // given
        val expected = mapOf(
            "en_US" to "en",
            "fr-CA" to "fr",
            "fra" to "fr",
            " DE " to "de",
        )

        // when
        val langs = expected.keys.associateWith(sut::language)

        // then
        assertEquals(expected, langs)
    }

    @Test
    fun `unknown languages are rejected`() {
        // given
        val values = listOf("xx_XX", "zzz", "", "English", "Chinese", "e")

        // when
        val langs = values.associateWith(sut::language)

        // then
        assertEquals(values.associateWith { null }, langs)
    }
}
