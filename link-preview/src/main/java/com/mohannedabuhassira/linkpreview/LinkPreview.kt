package com.mohannedabuhassira.linkpreview

import com.mohannedabuhassira.linkpreview.fetch.head.HeadFetcher
import com.mohannedabuhassira.linkpreview.fetch.head.UserAgentFetchRace
import com.mohannedabuhassira.linkpreview.fetch.head.UserAgents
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
 * @param extraUserAgents tried after the default ones, when none of them got a complete page. Each
 * must be printable ASCII, as an HTTP header is.
 * @param cacheSize how many URLs' metadata is kept, each for a day after it was last used; 0 keeps
 * none. Metadata without a title isn't kept, so a page that failed to load is tried again.
 * @param logger receives what's done for each link. By default, nothing is printed, pass
 * [LinkPreviewLogger.PRINT] to add logs from this library.
 */
public class LinkPreview(
    httpClient: OkHttpClient = OkHttpClient(),
    extraUserAgents: List<String> = emptyList(),
    cacheSize: Int = 100,
    logger: LinkPreviewLogger = LinkPreviewLogger.NONE,
) {
    init {
        require(cacheSize >= 0) { "The cache size can't be negative." }
        require(extraUserAgents.all { userAgent -> userAgent.all { it == '\t' || it in ' '..'~' } }) {
            "A user agent can only hold printable ASCII characters, as an HTTP header can."
        }
    }

    private val cache = MetadataCache(cacheSize, logger)
    private val fetchRace = UserAgentFetchRace(
        headFetcher = HeadFetcher(httpClient, logger),
        userAgents = UserAgents.DEFAULT + extraUserAgents,
        logger = logger,
    )
    private val extractor = MetadataExtractor(httpClient)

    /**
     * Fetches [url]'s `<head>` as the user agents and reads it, or gives the metadata kept for it.
     * When no page can be fetched, only the rules that work from the URL alone give values. Never
     * throws, except to cancel. Safe to call from the main thread.
     */
    public suspend fun scrape(url: String): Metadata =
        withContext(Dispatchers.IO) { cache.getOrElse(url) { extractor.extract(url, fetchRace.fetch(url)) } }
}
