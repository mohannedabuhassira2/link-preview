package com.mohannedabuhassira.linkpreview.fetch.ping

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.jupiter.api.Test
import java.io.IOException
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ReachabilityCheckerTest {
    private val requests = mutableListOf<Request>()

    /** A client that answers every request with [code], or fails like a dropped connection when null. */
    private fun web(code: Int?): OkHttpClient =
        OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                requests += chain.request()
                if (code == null) {
                    throw IOException("connection reset")
                }

                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(code)
                    .message("")
                    .body("x".toResponseBody())
                    .build()
            })
            .build()

    private suspend fun isReachable(code: Int?): Boolean =
        withContext(Dispatchers.Default) { ReachabilityChecker(web(code)).isReachable(THUMBNAIL) }

    @Test
    fun `a url that answers with part of its content is reachable`() = runTest {
        // given
        val code = 206

        // when
        val reachable = isReachable(code)

        // then
        assertTrue(reachable)
    }

    @Test
    fun `a url that answers 404 isn't reachable, like a youtube thumbnail that doesn't exist`() = runTest {
        // given
        val code = 404

        // when
        val reachable = isReachable(code)

        // then
        assertFalse(reachable)
    }

    @Test
    fun `a failed request isn't reachable`() = runTest {
        // given
        val code = null

        // when
        val reachable = isReachable(code)

        // then
        assertFalse(reachable)
    }

    @Test
    fun `only the first byte is asked for`() = runTest {
        // given
        val code = 206

        // when
        isReachable(code)

        // then
        assertEquals("bytes=0-0", requests.single().header("Range"))
    }

    private companion object {
        const val THUMBNAIL = "https://img.youtube.com/vi/dQw4w9WgXcQ/maxresdefault.jpg"
    }
}
