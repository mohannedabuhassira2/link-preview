package com.mohannedabuhassira.linkpreview.benchmark

import com.mohannedabuhassira.linkpreview.LinkPreview
import com.mohannedabuhassira.linkpreview.LinkPreviewLogger
import me.saket.unfurl.UnfurlLogger
import me.saket.unfurl.Unfurler
import okhttp3.OkHttpClient

/** A library being benchmarked, run as it's set up by default on the client it's given. */
internal class Library(
    val name: String,
    val fetch: suspend (client: OkHttpClient, url: String) -> Found
)

/** What a library found for a link. */
internal data class Found(val title: String?, val description: String?, val image: String?)

internal val LIBRARIES = listOf(
    Library("link-preview") { client, url ->
        val metadata = LinkPreview(client, logger = LinkPreviewLogger.NONE).scrape(url)
        Found(metadata.title, metadata.description, metadata.imageUrl)
    },
    Library("unfurl") { client, url ->
        val result = Unfurler(httpClient = client, logger = UnfurlLogger.noOp()).unfurl(url)
        Found(result?.title, result?.description, result?.thumbnail?.toString())
    },
    Library("metascraper") { client, url -> Metascraper.fetch(client, url) },
)
