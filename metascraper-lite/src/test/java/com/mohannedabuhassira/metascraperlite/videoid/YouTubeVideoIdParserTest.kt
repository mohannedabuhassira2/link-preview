package com.mohannedabuhassira.metascraperlite.videoid

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class YouTubeVideoIdParserTest {
    private val parser = YouTubeVideoIdParser()

    @Test
    fun `reads the id from every youtube url form`() {
        val urls = listOf(
            "https://www.youtube.com/watch?v=ABCDEFGHIJK",
            "https://youtube.com/watch?v=ABCDEFGHIJK&feature=share",
            "https://m.youtube.com/watch?feature=share&v=ABCDEFGHIJK",
            "https://www.youtube.com/watch?vi=ABCDEFGHIJK",
            "https://youtu.be/ABCDEFGHIJK",
            "https://youtu.be/ABCDEFGHIJK?si=xyz",
            "https://y2u.be/ABCDEFGHIJK",
            "https://www.youtube.com/shorts/ABCDEFGHIJK",
            "https://www.youtube.com/shorts/ABCDEFGHIJK?feature=share",
            "https://www.youtube.com/v/ABCDEFGHIJK",
            "https://www.youtube.com/vi/ABCDEFGHIJK",
            "https://www.youtube.com/watch/ABCDEFGHIJK",
            "https://www.youtube.com/e/ABCDEFGHIJK",
            "https://www.youtube.com/embed/ABCDEFGHIJK",
            "https://www.youtube-nocookie.com/embed/ABCDEFGHIJK?rel=0",
            "https://www.youtube.com/live/ABCDEFGHIJK",
            "https://www.youtube.com/watch?v=ABCDEFGHIJK#t=30s",
            "https://www.youtube.com/attribution_link?a=foo&u=%2Fwatch%3Fv%3DABCDEFGHIJK%26feature%3Dshare",
            "https://i.ytimg.com/an_webp/ABCDEFGHIJK/mqdefault_6s.webp",
            "https://www.google.com/url?q=x&url=https%3A%2F%2Fwww.youtube.com%2Fwatch%3Fv%3DABCDEFGHIJK&sa=D",
        )
        urls.forEach { assertEquals(it, "ABCDEFGHIJK", parser.parse(it)) }
    }

    @Test
    fun `no id for pages that are not videos`() {
        assertNull(parser.parse("https://www.youtube.com/"))
        assertNull(parser.parse("https://www.youtube.com/user/username"))
        assertNull(parser.parse("https://www.youtube.com/@HALIDONMUSIC"))
        assertNull(parser.parse("https://example.com/watch?v=ABCDEFGHIJK"))
        assertNull(parser.parse("https://www.google.com/url?url=https%3A%2F%2Fyoutu.be%2F%ZZ&sa=D"))
    }
}
