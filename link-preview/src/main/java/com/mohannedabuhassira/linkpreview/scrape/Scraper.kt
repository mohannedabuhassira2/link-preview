package com.mohannedabuhassira.linkpreview.scrape

import com.mohannedabuhassira.linkpreview.Metadata
import com.mohannedabuhassira.linkpreview.fetch.HeadFetcher
import com.mohannedabuhassira.linkpreview.fetch.LoadableImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flattenConcat
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull

/**
 * Fetches a page's `<head>` as several link-preview bots, reads the best one, and makes sure its
 * image loads for any client, falling back to the image another bot got.
 */
internal class Scraper(
    private val headFetcher: HeadFetcher,
    private val loadableImage: LoadableImage,
    private val extractor: MetadataExtractor,
    private val userAgents: List<String>,
) {
    suspend fun scrape(url: String): Metadata {
        val heads = fetchHeads(url, userAgents)
        val metadata = extractor.extract(url, heads?.best?.document)
        val image = metadata.image
        if (heads == null || image == null || loadableImage.loads(image)) {
            return metadata
        }

        return metadata.copy(image = loadableImageFor(url, heads, rejected = image))
    }

    private suspend fun loadableImageFor(
        url: String,
        heads: HeadFetcher.Heads,
        rejected: String,
    ): String? {
        val tried = mutableSetOf(rejected)

        heads.others.forEach { head ->
            loadableNewImage(url, head, tried)?.let { return it }
        }
        heads.unanswered.forEach { userAgent ->
            val head = fetchHeads(url, listOf(userAgent))?.best ?: return@forEach
            loadableNewImage(url, head, tried)?.let { return it }
        }

        return null
    }

    private suspend fun loadableNewImage(
        url: String,
        head: HeadFetcher.Head,
        tried: MutableSet<String>,
    ): String? {
        val image = extractor.extract(url, head.document).image ?: return null
        return image.takeIf { tried.add(it) && loadableImage.loads(it) }
    }

    private suspend fun fetchHeads(url: String, userAgents: List<String>): HeadFetcher.Heads? =
        try {
            headFetcher.fetch(url, userAgents)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
}
