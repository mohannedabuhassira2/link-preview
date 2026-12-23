package com.mohannedabuhassira.linkpreview

import com.mohannedabuhassira.linkpreview.fetch.HeadFetcher
import com.mohannedabuhassira.linkpreview.scrape.MetadataExtractor
import com.mohannedabuhassira.linkpreview.scrape.Scraper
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
 * @param httpClient used for every request; redirects are followed as it's configured to.
 * @param extraUserAgents tried after the default ones, when none of them got a complete page.
 */
public class LinkPreview(
    httpClient: OkHttpClient,
    extraUserAgents: List<String> = emptyList(),
) {
    private val scraper = Scraper(
        headFetcher = HeadFetcher(httpClient),
        extractor = MetadataExtractor(httpClient),
        userAgents = UserAgents.DEFAULT + extraUserAgents,
    )

    /**
     * Fetches [url]'s `<head>` as the user agents and reads it. When no page can be fetched,
     * only the rules that work from the URL alone give values. Never throws, except to cancel.
     */
    public suspend fun scrape(url: String): Metadata = scraper.scrape(url)
}
