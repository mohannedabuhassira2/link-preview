package com.mohannedabuhassira.linkpreview.sites

import com.mohannedabuhassira.linkpreview.clean.text.TextCleaner
import com.mohannedabuhassira.linkpreview.fetch.await
import com.mohannedabuhassira.linkpreview.fetch.ping.ReachabilityChecker
import com.mohannedabuhassira.linkpreview.page.Page
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import okhttp3.HttpUrl

/** Rules for YouTube links. */
internal class YouTubeRules(
    private val reachabilityChecker: ReachabilityChecker,
    private val textCleaner: TextCleaner,
    private val videoIdParser: YouTubeVideoIdParser = YouTubeVideoIdParser()
) : SiteRules {
    override fun test(url: HttpUrl): Boolean = isUrlOnDomains(url, DOMAINS)

    override fun title(page: Page): String? =
        page.tags.documentTitle
            ?.replaceFirst(TITLE_SUFFIX, "")
            ?.let(textCleaner::title)

    /**
     * For a Shorts link, the portrait thumbnail ([SHORTS_THUMBNAIL]) is tried first, as the others
     * are 16:9 frames cropped from a 9:16 video.
     */
    override suspend fun imageUrl(page: Page): String? {
        val id = videoIdParser.parse(page.url.toString()) ?: return null

        val resolutions = if (page.urls.any(::isShortsUrl)) {
            listOf(SHORTS_THUMBNAIL) + THUMBNAIL_RESOLUTIONS
        } else {
            THUMBNAIL_RESOLUTIONS
        }
        val urls = resolutions.map { resolution -> "https://img.youtube.com/vi/$id/$resolution" }

        return firstReachable(urls)
    }

    /** The first of [urls] that loads. They're all checked at once, and the rest are canceled. */
    private suspend fun firstReachable(urls: List<String>): String? = coroutineScope {
        val checks = urls.map { url -> async { reachabilityChecker.isReachable(url) } }
        val index = checks.indexOfFirst { it.await() }
        checks.forEach { it.cancel() }
        urls.getOrNull(index)
    }

    override fun siteName(page: Page): String = "YouTube"

    private fun isShortsUrl(url: HttpUrl): Boolean =
        test(url) && url.pathSegments.firstOrNull() == SHORTS_PATH

    private companion object {
        val DOMAINS = listOf(
            "youtube.com", "youtu.be", "youtube-nocookie.com", "youtubekids.com",
            "youtube.googleapis.com", "i.ytimg.com",
        )
        val TITLE_SUFFIX = Regex("(?:^|\\s+)- YouTube\\z")

        val THUMBNAIL_RESOLUTIONS = listOf(
            "maxresdefault.jpg", "sddefault.jpg", "hqdefault.jpg", "mqdefault.jpg", "default.jpg",
        )
        const val SHORTS_THUMBNAIL = "oar2.jpg"
        const val SHORTS_PATH = "shorts"
    }
}

