package com.mohannedabuhassira.linkpreview.fetch.head

import com.mohannedabuhassira.linkpreview.LinkPreviewLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Interceptor
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody
import okio.Buffer
import okio.BufferedSource
import okio.ForwardingSource
import okio.buffer
import org.junit.jupiter.api.Test
import java.io.IOException
import kotlin.test.assertEquals
import kotlin.test.assertNull

class HeadFetcherTest {

    /** A client that answers every request with the body [bodyFor] gives. */
    private fun web(bodyFor: () -> ResponseBody): OkHttpClient =
        OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("")
                    .body(bodyFor())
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
    fun `a connection dropped while reading the page is a failed request`() = runTest {
        // given
        val sut = headFetcher(web { body("<html><head><title>Half", drops = true) })

        // when
        val page = withContext(Dispatchers.Default) { sut.fetch(URL, "Bot") }

        // then
        assertNull(page)
    }

    @Test
    fun `a page that arrives whole is parsed up to its head`() = runTest {
        // given
        val sut = headFetcher(web { body(COMPLETE_PAGE) })

        // when
        val page = withContext(Dispatchers.Default) { sut.fetch(URL, "Bot") }

        // then
        assertEquals("Robots", page?.title())
    }

    private companion object {
        val URL = "https://example.com/post".toHttpUrl()

        const val COMPLETE_PAGE = "<html><head><title>Robots</title>" +
            "<meta property=\"og:description\" content=\"Full\">" +
            "<meta property=\"og:image\" content=\"/a.jpg\"></head><body></body></html>"
    }
}
