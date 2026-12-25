package com.mohannedabuhassira.linkpreview.fetch.head

import com.mohannedabuhassira.linkpreview.LinkPreviewLogger
import com.mohannedabuhassira.linkpreview.fetch.await
import kotlinx.coroutines.CancellationException
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.jsoup.nodes.Document
import org.jsoup.parser.Parser
import org.jsoup.parser.StreamParser

/**
 * Downloads a page up to the end of its `<head>` and stops, so a page of hundreds of KB costs a
 * few KB.
 */
internal class HeadFetcher(
    private val httpClient: OkHttpClient,
    private val logger: LinkPreviewLogger = LinkPreviewLogger.NONE
) {
    /**
     * [url]'s `<head>` as [userAgent] gets it, with the URL after redirects as its base URI. Null
     * when the answer isn't an HTML page or the request fails for any reason, such as a
     * [userAgent] OkHttp refuses, so one failed request never stops the others.
     */
    suspend fun fetch(url: HttpUrl, userAgent: String): Document? =
        try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", userAgent)
                .header("Accept", "text/html")
                .header("Accept-Language", "en-US,en;q=0.5")
                .build()

            httpClient.newCall(request).await().use { response ->
                if (response.isSuccessful && response.isHtml()) {
                    parseHead(response).also { page ->
                        val fields = page.previewFields()
                        logger.log("$url as $userAgent: HTTP ${response.code}, $fields of a title, a description and an image", null)
                    }
                } else {
                    logger.log("$url as $userAgent: HTTP ${response.code}, ${response.body.contentType()}, no HTML page", null)
                    null
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logger.log("$url as $userAgent: the request failed", e)
            null
        }

    /**
     * The stream is parsed as it's read, so reading stops once `<head>` is complete. **This is what
     * keeps the library's downloads small.** A failed read, such as a dropped connection, throws.
     */
    private fun parseHead(response: Response): Document =
        StreamParser(Parser.htmlParser()).use { parser ->
            parser.parse(response.body.charStream().buffered(), response.request.url.toString())
            parser.selectFirst("head")
            parser.document()
        }

    private fun Response.isHtml(): Boolean {
        val type = body.contentType() ?: return false
        return type.type == "text" && type.subtype == "html"
    }
}
