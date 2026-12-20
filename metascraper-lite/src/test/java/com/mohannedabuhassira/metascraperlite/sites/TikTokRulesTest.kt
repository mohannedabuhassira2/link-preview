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
import kotlin.test.assertNull

class TikTokRulesTest {
    @MockK
    private lateinit var textCleaner: TextCleaner

    @MockK
    private lateinit var imageUrlCleaner: ImageUrlCleaner

    private lateinit var sut: TikTokRules

    @BeforeEach
    fun setUp() {
        MockKAnnotations.init(this)
        textCleaner.passValuesThrough()
        imageUrlCleaner.passValuesThrough()
        sut = TikTokRules(textCleaner, imageUrlCleaner)
    }

    @Test
    fun `a video shared to bots gets its author from the og title and its date from the video id`() {
        // given
        val page = page("https://www.tiktok.com/@temsbaby/video/7625065799304138005") {
            property("og:title", "Watch the full video now! TikTok · Tems")
        }

        // when
        val title = sut.title(page)
        val author = sut.author(page)
        val date = sut.date(page)
        val description = sut.description(page)

        // then
        assertEquals("Watch the full video now! TikTok · Tems (@temsbaby) on TikTok", title)
        assertEquals("Watch the full video now! TikTok · Tems", author)
        assertEquals("2026-04-05T00:29:37.000Z", date)
        assertNull(description)
    }

    @Test
    fun `the page's video data wins over its og tags`() = runTest {
        // given
        val videoData = """
            {"__DEFAULT_SCOPE__":{"webapp.video-detail":{"itemInfo":{"itemStruct":{
              "desc":"Scramble up ur name & I’ll try to guess it",
              "createTime":"1589470496",
              "author":{"nickname":"Scout, Suki & Stella","uniqueId":"scout2015"},
              "video":{"cover":"https://cdn.example.com/cover.jpg"}
            }}}}}
        """.trimIndent()
        val page = page("https://www.tiktok.com/@scout2015/video/abc") {
            property("og:title", "Someone else on TikTok")
            raw("""<script id="__UNIVERSAL_DATA_FOR_REHYDRATION__" type="application/json">$videoData</script>""")
        }

        // when
        val title = sut.title(page)
        val author = sut.author(page)
        val description = sut.description(page)
        val image = sut.image(page)
        val date = sut.date(page)

        // then
        assertEquals("Scout, Suki & Stella (@scout2015) on TikTok", title)
        assertEquals("Scout, Suki & Stella", author)
        assertEquals("Scramble up ur name & I’ll try to guess it", description)
        assertEquals("https://cdn.example.com/cover.jpg", image)
        assertEquals("2020-05-14T15:34:56.000Z", date)
    }
}
