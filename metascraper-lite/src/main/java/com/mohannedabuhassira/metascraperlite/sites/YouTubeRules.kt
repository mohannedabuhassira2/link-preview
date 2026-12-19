package com.mohannedabuhassira.metascraperlite.sites

import com.mohannedabuhassira.metascraperlite.fetch.ReachableUrl
import com.mohannedabuhassira.metascraperlite.rules.Page
import com.mohannedabuhassira.metascraperlite.rules.SiteRules
import com.mohannedabuhassira.metascraperlite.rules.isUrlOnDomains
import com.mohannedabuhassira.metascraperlite.generic.firstOf
import com.mohannedabuhassira.metascraperlite.text.DateCleaner
import com.mohannedabuhassira.metascraperlite.text.TextCleaner
import com.mohannedabuhassira.metascraperlite.videoid.YouTubeVideoIdParser
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import okhttp3.HttpUrl

/**
 * metascraper-youtube (metascraper-youtube/src/index.js).
 *
 * Differs: `author` and `date` read microdata YouTube writes in a `<div>` right after its meta
 * tags. That `<div>` ends the parsed head, so it's just past where `HeadFetcher` stops reading
 * and they find nothing.
 */
internal class YouTubeRules(
    private val reachableUrl: ReachableUrl,
    private val videoIdParser: YouTubeVideoIdParser,
    private val textCleaner: TextCleaner,
    private val dateCleaner: DateCleaner
) : SiteRules {
    override fun test(url: HttpUrl): Boolean = isUrlOnDomains(url, DOMAINS)

    override fun title(page: Page): String? =
        page.tags.documentTitle
            ?.replaceFirst(TITLE_SUFFIX, "")
            ?.let(textCleaner::title)

    /**
     * My addition, not in metascraper: for a Shorts link, the portrait thumbnail
     * ([SHORTS_THUMBNAIL]) is tried first, as the others are 16:9 frames cropped from a 9:16 video.
     */
    override suspend fun image(page: Page): String? {
        val id = videoIdParser.parse(page.url.toString()) ?: return null

        val resolutions = if (page.urls.any(::isShortsUrl)) {
            listOf(SHORTS_THUMBNAIL) + THUMBNAIL_RESOLUTIONS
        } else {
            THUMBNAIL_RESOLUTIONS
        }
        val urls = resolutions.map { resolution -> "https://img.youtube.com/vi/$id/$resolution" }

        return locate(urls) { url -> reachableUrl.isReachable(url) }
    }

    private suspend fun <T> locate(items: List<T>, test: suspend (T) -> Boolean): T? = coroutineScope {
        val checks = items.map { item -> async { test(item) } }
        val index = checks.indexOfFirst { it.await() }
        checks.forEach { it.cancel() }
        items.getOrNull(index)
    }

    override fun author(page: Page): String? =
        firstOf(
            { page.tags.firstText(USER_INFO) },
            { page.tags.attr(AUTHOR_NAME, CONTENT) },
        ) { textCleaner.author(it) }

    override fun date(page: Page): String? =
        page.tags.attr(UPLOAD_DATE, CONTENT)
            ?.let(dateCleaner::date)

    override fun publisher(page: Page): String = "YouTube"

    private fun isShortsUrl(url: HttpUrl): Boolean =
        test(url) && url.pathSegments.firstOrNull() == SHORTS_PATH

    private companion object {
        val DOMAINS = listOf(
            "youtube.com", "youtu.be", "youtube-nocookie.com", "youtubekids.com",
            "youtube.googleapis.com", "i.ytimg.com",
        )
        const val TITLE_SUFFIX = " - YouTube"

        const val USER_INFO = "[class*=user-info]"
        const val AUTHOR_NAME = "[itemprop=author] [itemprop=name]"
        const val UPLOAD_DATE = "[itemprop=uploadDate]"
        const val CONTENT = "content"

        val THUMBNAIL_RESOLUTIONS = listOf(
            "maxresdefault.jpg", "sddefault.jpg", "hqdefault.jpg", "mqdefault.jpg", "default.jpg",
        )
        const val SHORTS_THUMBNAIL = "oar2.jpg"
        const val SHORTS_PATH = "shorts"
    }
}

