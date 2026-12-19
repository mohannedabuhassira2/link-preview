package com.mohannedabuhassira.metascraperlite.fetch

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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
 * few KB. Not part of metascraper, which is given the HTML; this follows saket/unfurl.
 */
internal class HeadFetcher(private val httpClient: OkHttpClient) {
    /**
     * The page's `<head>`, with the URL after redirects as its base URI. Null when no user agent
     * got an HTML page.
     *
     * Each of [userAgents] starts [FALLBACK_DELAY] after the one before. The first page with a
     * title or description wins and cancels the rest; failing that, the last page that arrived.
     */
    suspend fun fetch(url: String, userAgents: List<String>): Document? {
        val httpUrl = url.trim().toHttpUrlOrNull() ?: return null
        if (userAgents.isEmpty()) {
            return null
        }

        return coroutineScope {
            val pages = Channel<Document?>(capacity = userAgents.size)
            val attempts = userAgents.mapIndexed { index, userAgent ->
                launch {
                    delay(FALLBACK_DELAY * index)
                    pages.send(download(httpUrl, userAgent))
                }
            }

            var lastPage: Document? = null
            repeat(userAgents.size) {
                val page = pages.receive() ?: return@repeat
                if (page.hasTitleOrDescription()) {
                    attempts.forEach { it.cancel() }
                    return@coroutineScope page
                }

                lastPage = page
            }
            lastPage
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
                    parseHead(response)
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

    private fun Document.hasTitleOrDescription(): Boolean =
        title().isNotBlank() || PREVIEW_TAGS.any { tag ->
            select("meta[name=$tag], meta[property=$tag]")
                .any { it.attr("content").isNotBlank() }
        }

    private companion object {
        val FALLBACK_DELAY = 1.seconds

        val PREVIEW_TAGS = listOf(
            "og:title", "twitter:title", "og:description", "twitter:description", "description",
        )
    }
}
