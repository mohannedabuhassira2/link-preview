package com.mohannedabuhassira.linkpreview.fetch.head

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
import org.jsoup.nodes.Document
import kotlin.time.Duration.Companion.seconds

/**
 * Fetches a page's `<head>` as each of [userAgents] and keeps the best one, as sites answer each
 * user agent differently.
 */
internal class UserAgentFetchRace(
    private val headFetcher: HeadFetcher,
    private val userAgents: List<String>,
    private val logger: LinkPreviewLogger = LinkPreviewLogger.NONE
) {
    /**
     * The page's best `<head>` among the ones [userAgents] got, with the URL after redirects as its
     * base URI. Null when none got an HTML page.
     *
     * [userAgents] are tried in order, staggered like Happy Eyeballs (RFC 8305): the next one starts
     * once the one before got a page without a title, a description and an image, got no page, or
     * hasn't answered within [SLOW_ANSWER]. A slow one keeps going while the next one asks. The
     * first page with all three is the best and cancels the rest; failing that, the page with the
     * most of them, the earliest user agent's on a tie.
     */
    suspend fun fetch(url: String): Document? {
        val httpUrl = url.trim().toHttpUrlOrNull() ?: return null
        val arrived = mutableListOf<IndexedValue<Document>>()

        val complete = pagesAsTheyArrive(httpUrl)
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
    private fun pagesAsTheyArrive(url: HttpUrl): Flow<IndexedValue<Document?>> =
        channelFlow {
            for ((index, userAgent) in userAgents.withIndex()) {
                val page = async { headFetcher.fetch(url, userAgent) }
                launch { send(IndexedValue(index, page.await())) }

                withTimeoutOrNull(SLOW_ANSWER) { page.join() }
                if (!page.isCompleted) {
                    logger.log("$url: no answer as $userAgent within $SLOW_ANSWER, asking the next user agent too", null)
                } else if (page.await()?.isComplete() == true) {
                    break
                }
            }
        }

    private companion object {
        val SLOW_ANSWER = 2.seconds
    }
}
