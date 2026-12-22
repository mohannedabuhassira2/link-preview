package com.mohannedabuhassira.linkpreview

import com.mohannedabuhassira.linkpreview.fetch.HeadFetcher
import com.mohannedabuhassira.linkpreview.fetch.LoadableImage
import com.mohannedabuhassira.linkpreview.scrape.MetadataExtractor
import com.mohannedabuhassira.linkpreview.scrape.Scraper
import okhttp3.OkHttpClient

/**
 * Reads a page's metadata (title, description, image and so on) from its URL and its `<head>`.
 * Only the `<head>` is downloaded, so a page of hundreds of KB costs a few KB.
 *
 * For each field, the rules for the page's site run first, then the rules for every page.
 *
 * @param httpClient used for every request; redirects are followed as it's configured to.
 * @param userAgents the link-preview bots pages are fetched as, tried in order, each starting a
 * second after the one before. Sites answer each bot differently: the first page with a title, a
 * description and an image wins, else the one with the most of them. Add your own to
 * [UserAgents.LINK_PREVIEW_BOTS], or replace them.
 */
public class LinkPreview(
    httpClient: OkHttpClient,
    userAgents: List<String> = UserAgents.LINK_PREVIEW_BOTS
) {
    init {
        require(userAgents.isNotEmpty()) { "At least one user agent is needed to fetch pages." }
    }

    private val scraper = Scraper(
        headFetcher = HeadFetcher(httpClient),
        loadableImage = LoadableImage(httpClient),
        extractor = MetadataExtractor(httpClient),
        userAgents = userAgents,
    )

    /**
     * Fetches [url]'s `<head>` as the link-preview bots and reads it. When no page can be fetched,
     * only the rules that work from the URL alone give values. [Metadata.image] is checked to load
     * for any client; when it doesn't, the other bots' pages are read for theirs. Never throws,
     * except to cancel.
     */
    public suspend fun scrape(url: String): Metadata = scraper.scrape(url)
}
