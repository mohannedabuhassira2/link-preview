package com.mohannedabuhassira.linkpreview.fetch

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onEach
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.jsoup.nodes.Document
import org.jsoup.parser.Parser
import org.jsoup.parser.StreamParser
import java.io.IOException
import kotlin.time.Duration.Companion.seconds

/**
 * Downloads a page up to the end of its `<head>` and stops, so a page of hundreds of KB costs a
 * few KB.
 */
internal class HeadFetcher(private val httpClient: OkHttpClient) {
    /** A page's `<head>`, with the URL after redirects as its base URI, and who it was sent to. */
    class Head(val document: Document, val userAgent: String)

    /**
     * Every page that arrived, [best] first and the rest in [userAgents][fetch] order, and the user
     * agents that were canceled before they answered.
     */
    class Heads(val best: Head, val others: List<Head>, val unanswered: List<String>)

    /**
     * The page's `<head>` as each user agent got it. Null when no user agent got an HTML page.
     *
     * Each of [userAgents] starts [FALLBACK_DELAY] after the one before, as sites answer link-preview
     * bots differently. The first page with a title, a description and an image is the best and
     * cancels the rest; failing that, the page with the most of them, the earliest user agent's on a
     * tie.
     */
    suspend fun fetch(url: String, userAgents: List<String>): Heads? {
        val httpUrl = url.trim().toHttpUrlOrNull() ?: return null
        val answered = mutableSetOf<Int>()
        val arrived = mutableListOf<IndexedValue<Head>>()

        val complete = userAgents
            .mapIndexed { index, userAgent ->
                flow {
                    delay(FALLBACK_DELAY * index)
                    emit(IndexedValue(index, download(httpUrl, userAgent)))
                }
            }
            .merge()
            .onEach { (index, _) -> answered += index }
            .mapNotNull { (index, page) -> page?.let { IndexedValue(index, it) } }
            .onEach { arrived += it }
            .firstOrNull { (_, page) -> page.document.previewFields() == PREVIEW_FIELDS }
            ?.value

        val inOrder = arrived.sortedBy { it.index }.map { it.value }
        val best = complete ?: inOrder.maxByOrNull { it.document.previewFields() } ?: return null

        return Heads(
            best = best,
            others = inOrder - best,
            unanswered = userAgents.filterIndexed { index, _ -> index !in answered },
        )
    }

    private suspend fun download(url: HttpUrl, userAgent: String): Head? {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .header("Accept", "text/html")
            .header("Accept-Language", "en-US,en;q=0.5")
            .build()

        return try {
            httpClient.newCall(request).await().use { response ->
                if (response.isSuccessful && response.isHtml()) {
                    Head(parseHead(response), userAgent)
                } else {
                    null
                }
            }
        } catch (_: IOException) {
            null
        }
    }

    /** The stream is parsed as it's read, so reading stops once `<head>` is complete. */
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
        val FALLBACK_DELAY = 1.seconds

        const val PREVIEW_FIELDS = 3
        val TITLE_TAGS = listOf("og:title", "twitter:title")
        val DESCRIPTION_TAGS = listOf("og:description", "twitter:description", "description")
        val IMAGE_TAGS = listOf("og:image", "og:image:url", "og:image:secure_url", "twitter:image", "twitter:image:src")
    }
}
