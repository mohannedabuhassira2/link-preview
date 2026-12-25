package com.mohannedabuhassira.linkpreview.fetch

import com.mohannedabuhassira.linkpreview.LinkPreviewLogger
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.jsoup.nodes.Document
import org.jsoup.parser.Parser
import org.jsoup.parser.StreamParser
import java.io.IOException
import java.io.UncheckedIOException
import kotlin.time.Duration.Companion.seconds

/**
 * Downloads a page up to the end of its `<head>` and stops, so a page of hundreds of KB costs a
 * few KB.
 */
internal class HeadFetcher(
    private val httpClient: OkHttpClient,
    private val logger: LinkPreviewLogger = LinkPreviewLogger.PRINT,
) {
    /**
     * The page's best `<head>` among the ones [userAgents] got, with the URL after redirects as its
     * base URI. Null when none got an HTML page.
     *
     * Sites answer each user agent differently, so [userAgents] are tried in order, staggered like
     * Happy Eyeballs (RFC 8305): the next one starts once the one before got a page without a title,
     * a description and an image, got no page, or hasn't answered within [SLOW_ANSWER]. A slow one
     * keeps going while the next one asks. The first page with all three is the best and cancels the
     * rest; failing that, the page with the most of them, the earliest user agent's on a tie.
     */
    suspend fun fetch(url: String, userAgents: List<String>): Document? {
        val httpUrl = url.trim().toHttpUrlOrNull() ?: return null
        val arrived = mutableListOf<IndexedValue<Document>>()

        val complete = downloads(httpUrl, userAgents)
            .mapNotNull { (index, page) -> page?.let { IndexedValue(index, it) } }
            .onEach { arrived += it }
            .firstOrNull { (_, page) -> page.isComplete() }
            ?.value

        return complete ?: arrived
            .sortedBy { it.index }
            .map { it.value }
            .maxByOrNull { it.previewFields() }
    }

    /**
     * Each user agent's page as it arrives, null when it got none. The next user agent starts once
     * the one before answered without a complete page, or after [SLOW_ANSWER]; none start after a
     * complete page.
     */
    private fun downloads(url: HttpUrl, userAgents: List<String>): Flow<IndexedValue<Document?>> =
        channelFlow {
            for ((index, userAgent) in userAgents.withIndex()) {
                val page = async { download(url, userAgent) }
                launch { send(IndexedValue(index, page.await())) }

                withTimeoutOrNull(SLOW_ANSWER) { page.join() }
                if (!page.isCompleted) {
                    logger.log("$url: no answer as $userAgent within $SLOW_ANSWER, asking the next user agent too", null)
                } else if (page.await()?.isComplete() == true) {
                    break
                }
            }
        }

    private suspend fun download(url: HttpUrl, userAgent: String): Document? {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .header("Accept", "text/html")
            .header("Accept-Language", "en-US,en;q=0.5")
            .build()

        return try {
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
        } catch (e: IOException) {
            logger.log("$url as $userAgent: the request failed", e)
            null
        }
    }

    /**
     * The stream is parsed as it's read, so reading stops once `<head>` is complete. **This is what
     * keeps the library's downloads small.**
     *
     * jsoup wraps a failed read in [UncheckedIOException]; it's unwrapped so it fails like any other
     * request.
     */
    private fun parseHead(response: Response): Document =
        try {
            StreamParser(Parser.htmlParser()).use { parser ->
                parser.parse(response.body.charStream().buffered(), response.request.url.toString())
                parser.selectFirst("head")
                parser.document()
            }
        } catch (e: UncheckedIOException) {
            throw e.cause ?: IOException(e)
        }

    private fun Response.isHtml(): Boolean {
        val type = body.contentType() ?: return false
        return type.type == "text" && type.subtype == "html"
    }

    private fun Document.isComplete(): Boolean = previewFields() == PREVIEW_FIELDS

    /** How many of a title, a description and an image the page has. */
    private fun Document.previewFields(): Int =
        listOf(
            title().isNotBlank() || hasContent(TITLE_TAGS),
            hasContent(DESCRIPTION_TAGS),
            hasContent(IMAGE_TAGS),
        ).count { it }

    private fun Document.hasContent(tags: List<String>): Boolean =
        tags.any { tag ->
            select("meta[name=$tag], meta[property=$tag]")
                .any { it.attr("content").isNotBlank() }
        }

    private companion object {
        val SLOW_ANSWER = 2.seconds

        const val PREVIEW_FIELDS = 3
        val TITLE_TAGS = listOf("og:title", "twitter:title")
        val DESCRIPTION_TAGS = listOf("og:description", "twitter:description", "description")
        val IMAGE_TAGS = listOf("og:image", "og:image:url", "og:image:secure_url", "twitter:image", "twitter:image:src")
    }
}
