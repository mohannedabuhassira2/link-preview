package com.mohannedabuhassira.metascraperlite

import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test

class MetascraperLiteImageInterceptorTest {

    /** The User-Agent the server sees for [url], given the app's own [userAgent]. */
    private fun userAgentSentFor(url: String, userAgent: String): String? {
        var sent: String? = null
        val client = OkHttpClient.Builder()
            .addInterceptor(MetascraperLiteImageInterceptor())
            .addInterceptor(Interceptor { chain ->
                sent = chain.request().header("User-Agent")
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("")
                    .body(ByteArray(0).toResponseBody())
                    .build()
            })
            .build()
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .build()
        client.newCall(request).execute().close()
        return sent
    }

    @Test
    fun `facebook's lookaside images are requested as facebook's crawler`() {
        val userAgent = userAgentSentFor("https://lookaside.fbsbx.com/lookaside/crawler/media/?media_id=1", "Coil")

        assertEquals(UserAgents.FACEBOOK_CRAWLER, userAgent)
    }

    @Test
    fun `other images are left untouched`() {
        val userAgent = userAgentSentFor("https://i.ytimg.com/vi/abc/hqdefault.jpg", "Coil")

        assertEquals("Coil", userAgent)
    }
}
