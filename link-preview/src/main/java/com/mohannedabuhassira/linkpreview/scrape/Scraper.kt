package com.mohannedabuhassira.linkpreview.scrape

import com.mohannedabuhassira.linkpreview.LinkPreviewLogger
import com.mohannedabuhassira.linkpreview.Metadata
import com.mohannedabuhassira.linkpreview.fetch.HeadFetcher
import kotlinx.coroutines.CancellationException

/** Fetches a page's `<head>` as several user agents and reads the best one. */
internal class Scraper(
    private val headFetcher: HeadFetcher,
    private val extractor: MetadataExtractor,
    private val userAgents: List<String>,
    private val logger: LinkPreviewLogger = LinkPreviewLogger.DEFAULT,
) {
    suspend fun scrape(url: String): Metadata {
        val document = try {
            headFetcher.fetch(url, userAgents)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logger.log("$url: couldn't be fetched", e)
            null
        }
        return extractor.extract(url, document)
    }
}
