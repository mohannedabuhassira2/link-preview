package com.mohannedabuhassira.linkpreview.fetch

import com.mohannedabuhassira.linkpreview.LinkPreviewLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import okhttp3.Interceptor
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody
import okio.Buffer
import okio.BufferedSource
import okio.ForwardingSource
import okio.buffer
import org.junit.jupiter.api.Test
import java.io.IOException
import kotlin.test.assertEquals

class HeadFetcherTest {

    /** A client that answers every request with the body [bodyFor] gives it. */
    private fun web(bodyFor: (Request) -> ResponseBody): OkHttpClient =
        OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("")
                    .body(bodyFor(chain.request()))
                    .build()
            })
            .build()

    /** An HTML body of [html] that fails like a reset connection once it's read, when [drops]. */
    private fun body(html: String, drops: Boolean = false): ResponseBody =
        object : ResponseBody() {
            override fun contentType(): MediaType = "text/html; charset=utf-8".toMediaType()

            override fun contentLength(): Long = -1

            override fun source(): BufferedSource =
                object : ForwardingSource(Buffer().writeUtf8(html)) {
                    override fun read(sink: Buffer, byteCount: Long): Long {
                        val read = super.read(sink, byteCount)
                        if (read == -1L && drops) {
                            throw IOException("Connection reset")
                        }
                        return read
                    }
                }.buffer()
        }

    private fun headFetcher(client: OkHttpClient) = HeadFetcher(client, LinkPreviewLogger.NONE)

    @Test
    fun `a connection dropped while reading one user agent's page leaves the others' pages`() = runTest {
        // given
        val sut = headFetcher(web { request ->
            if (request.header("User-Agent") == "Dropped") {
                body("<html><head><title>Half", drops = true)
            } else {
                body(COMPLETE_PAGE)
            }
        })

        // when
        val page = withContext(Dispatchers.Default) { sut.fetch(URL, listOf("Dropped", "Fine")) }

        // then
        assertEquals("Robots", page?.title())
    }

    private companion object {
        const val URL = "https://example.com/post"

        const val COMPLETE_PAGE = "<html><head><title>Robots</title>" +
            "<meta property=\"og:description\" content=\"Full\">" +
            "<meta property=\"og:image\" content=\"/a.jpg\"></head><body></body></html>"
    }
}
