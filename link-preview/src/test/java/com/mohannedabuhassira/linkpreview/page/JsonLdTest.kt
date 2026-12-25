package com.mohannedabuhassira.linkpreview.page

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class JsonLdTest {
    private fun jsonLd(vararg scripts: String) = JsonLd.parse(scripts.toList())

    @Test
    fun `a path is read from the first block that has a value there`() {
        // given
        val sut = jsonLd("""{"@type": "WebSite"}""", """{"publisher": {"name": "Example"}}""")

        // when
        val publisher = sut.text("publisher.name")

        // then
        assertEquals("Example", publisher)
    }

    @Test
    fun `values at the path's nesting are joined with and`() {
        // given
        val sut = jsonLd("""{"author": [{"name": "Ada Lovelace"}, {"name": "Alan Turing"}]}""")

        // when
        val author = sut.text("author.name")

        // then
        assertEquals("Ada Lovelace and Alan Turing", author)
    }

    @Test
    fun `a path that isn't at the top is searched for at any depth`() {
        // given
        val sut = jsonLd("""{"mainEntity": {"author": {"name": "Jane Doe"}}}""")

        // when
        val author = sut.text("author.name")

        // then
        assertEquals("Jane Doe", author)
    }

    @Test
    fun `a graph's items are each read with the graph's other properties`() {
        // given
        val sut = jsonLd(
            """{"@context": "https://schema.org", "inLanguage": "en", "@graph": [{"@type": "WebSite"}, {"headline": "Robots"}]}"""
        )

        // when
        val values = listOf(sut.text("headline"), sut.text("inLanguage"))

        // then
        assertEquals(listOf("Robots", "en"), values)
    }

    @Test
    fun `a top-level array's items are read in page order`() {
        // given
        val sut = jsonLd("""[{"headline": "First"}, {"@type": "WebSite"}]""", """{"headline": "Second"}""")

        // when
        val headline = sut.text("headline")

        // then
        assertEquals("First", headline)
    }

    @Test
    fun `html entities are decoded`() {
        // given
        val sut = jsonLd("""{"headline": "Tom &amp; Jerry"}""")

        // when
        val headline = sut.text("headline")

        // then
        assertEquals("Tom & Jerry", headline)
    }

    @Test
    fun `a block that isn't valid json is skipped`() {
        // given
        val sut = jsonLd("""{"headline": """, """{"headline": "Robots"}""")

        // when
        val headline = sut.text("headline")

        // then
        assertEquals("Robots", headline)
    }

    @Test
    fun `a number gives null`() {
        // given
        val sut = jsonLd("""{"wordCount": 1200}""")

        // when
        val wordCount = sut.text("wordCount")

        // then
        assertNull(wordCount)
    }

    @Test
    fun `an object gives its name`() {
        // given
        val sut = jsonLd("""{"publisher": {"@type": "Organization", "name": "Example"}}""")

        // when
        val publisher = sut.text("publisher")

        // then
        assertEquals("Example", publisher)
    }

    @Test
    fun `an object is read from its path`() {
        // given
        val sut = jsonLd("""{"publisher": {"logo": {"url": "https://example.com/logo.png", "width": 60}}}""")

        // when
        val logo = sut.objectAt("publisher.logo")

        // then
        assertEquals("https://example.com/logo.png", logo?.get("url")?.toString()?.trim('"'))
        assertNull(sut.objectAt("publisher.logo.url"))
    }
}
