package com.mohannedabuhassira.metascraperlite

import io.mockk.MockKAnnotations
import io.mockk.every
import io.mockk.impl.annotations.RelaxedMockK
import io.mockk.slot
import io.mockk.verify
import okhttp3.Interceptor
import okhttp3.Request
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class MetascraperLiteImageInterceptorTest {
    @RelaxedMockK
    private lateinit var chain: Interceptor.Chain

    private lateinit var sut: MetascraperLiteImageInterceptor

    @BeforeEach
    fun setUp() {
        MockKAnnotations.init(this)
        sut = MetascraperLiteImageInterceptor()
    }

    /** Has [chain] start with a request for [url] from the app's own "Coil" user agent. */
    private fun requestFromApp(url: String) {
        every { chain.request() } returns Request.Builder()
            .url(url)
            .header("User-Agent", "Coil")
            .build()
    }

    /** The User-Agent of the request [sut] passed on. */
    private fun userAgentSent(): String? {
        val sent = slot<Request>()
        verify { chain.proceed(capture(sent)) }
        return sent.captured.header("User-Agent")
    }

    @Test
    fun `facebook's lookaside images are requested as facebook's crawler`() {
        // given
        requestFromApp("https://lookaside.fbsbx.com/lookaside/crawler/media/?media_id=1")

        // when
        sut.intercept(chain)

        // then
        assertEquals(UserAgents.FACEBOOK_CRAWLER, userAgentSent())
    }

    @Test
    fun `other images are left untouched`() {
        // given
        requestFromApp("https://i.ytimg.com/vi/abc/hqdefault.jpg")

        // when
        sut.intercept(chain)

        // then
        assertEquals("Coil", userAgentSent())
    }
}
