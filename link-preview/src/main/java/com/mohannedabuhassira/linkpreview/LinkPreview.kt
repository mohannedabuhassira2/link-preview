package com.mohannedabuhassira.linkpreview

import com.mohannedabuhassira.linkpreview.fetch.head.HeadFetcher
import com.mohannedabuhassira.linkpreview.fetch.head.UserAgentFetchRace
import com.mohannedabuhassira.linkpreview.scrape.MetadataCache
import com.mohannedabuhassira.linkpreview.scrape.MetadataExtractor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient

/**
 * Reads a page's metadata (title, description, image and so on) from its URL and its `<head>`.
 * Only the `<head>` is downloaded, so a page of hundreds of KB costs a few KB.
 *
 * For each field, the rules for the page's site run first, then the rules for every page.
 *
 * Pages are fetched as link-preview bots and then a browser, tried in order, as sites answer each one
 * differently: the first page with a title, a description and an image wins and the rest aren't
 * asked; else the one with the most of them. One that's slow to answer doesn't hold up the next.
 *
 * @param httpClient used for every request; redirects are followed as it's configured to. Pass
 * the app's own client to share its connections; by default the library makes its own.
 * @param userAgents asked as, in order; [UserAgents.DEFAULT] when not given. To add your own, pass
 * `UserAgents.DEFAULT + "MyBot/1.0"`: leaving the defaults out can make previews less complete.
 * @param cacheSize how many URLs' metadata is kept, each for a day after it was last used.
 * Metadata without a title isn't kept, so a page that failed to load is tried again. 0 turns the
 * cache off: every call fetches the page, even for a URL that's already being fetched.
 * @param logger receives what's done for each link. By default, nothing is printed, pass
 * [LinkPreviewLogger.PRINT] to add logs from this library.
 * @throws IllegalArgumentException when [cacheSize] is negative.
 */
public class LinkPreview(
    httpClient: OkHttpClient = OkHttpClient(),
    userAgents: List<String> = UserAgents.DEFAULT,
    cacheSize: Int = 100,
    logger: LinkPreviewLogger = LinkPreviewLogger.NONE
) {
    init {
        require(cacheSize >= 0) { "The cache size can't be negative." }
    }

    private val cache = MetadataCache(cacheSize, logger)
    private val fetchRace = UserAgentFetchRace(
        headFetcher = HeadFetcher(httpClient, logger),
        userAgents = userAgents,
        logger = logger,
    )
    private val extractor = MetadataExtractor(httpClient)

    /**
     * Fetches [url]'s `<head>` as the user agents and reads it, or gives the metadata kept for it.
     * Safe to call from the main thread.
     *
     * @param url the link to preview, as the user shared it. Short links are followed as far as the
     * client follows redirects.
     * @return the page's metadata, never null. Fields the page doesn't have are null. When no page
     * can be fetched, it still holds the URL and whatever the rules can read from the URL alone,
     * such as a YouTube video's thumbnail, and the logger says why. When [url] isn't a valid
     * http(s) URL, it holds only [url].
     * @throws kotlinx.coroutines.CancellationException only when the calling coroutine is canceled.
     * A failed request, a site that blocks bots or a page that isn't HTML never throws.
     */
    public suspend fun scrape(url: String): Metadata = withContext(Dispatchers.IO) {
        cache.getOrScrape(url) {
            extractor.extract(url, fetchRace.fetch(url))
        }
    }
}
