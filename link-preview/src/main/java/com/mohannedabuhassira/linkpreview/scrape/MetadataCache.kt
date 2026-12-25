package com.mohannedabuhassira.linkpreview.scrape

import com.mohannedabuhassira.linkpreview.LinkPreviewLogger
import com.mohannedabuhassira.linkpreview.Metadata
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * The last [maxSize] URLs' metadata, each kept until it goes unused for [expireAfterAccess]. Only
 * metadata with a title is kept, so a page that failed to load is tried again next time. Calls for
 * a URL that's already being scraped wait for that scrape instead of starting another.
 *
 * A [maxSize] of 0 turns all of this off: every call scrapes.
 */
internal class MetadataCache(
    private val maxSize: Int,
    private val logger: LinkPreviewLogger,
    private val expireAfterAccess: Duration = 24.hours,
    private val timeSource: TimeSource = TimeSource.Monotonic
) {
    private class Entry(val metadata: Metadata, var lastUsed: TimeMark)

    private sealed interface Lookup {
        class Cached(val metadata: Metadata) : Lookup

        class Running(val result: CompletableDeferred<Metadata>) : Lookup

        class Missing(val result: CompletableDeferred<Metadata>) : Lookup
    }

    private val lock = Any()

    private val entries = object : LinkedHashMap<String, Entry>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Entry>): Boolean = size > maxSize
    }

    private val inFlight = mutableMapOf<String, CompletableDeferred<Metadata>>()

    suspend fun getOrScrape(url: String, scrape: suspend () -> Metadata): Metadata {
        if (maxSize == 0) {
            return scrape()
        }

        // Runs again only when the scrape this caller waited for was canceled.
        while (true) {
            when (val lookup = lookUp(url)) {
                is Lookup.Cached -> {
                    logger.log("$url: from the cache", null)
                    return lookup.metadata
                }
                is Lookup.Running -> {
                    logger.log("$url: waiting for the scrape already running", null)
                    awaitOrNull(lookup.result)?.let { return it }
                }
                is Lookup.Missing -> return scrapeAndKeep(url, lookup.result, scrape)
            }
        }
    }

    private fun lookUp(url: String): Lookup = synchronized(lock) {
        val metadata = cached(url)
        val running = inFlight[url]
        when {
            metadata != null -> Lookup.Cached(metadata)
            running != null -> Lookup.Running(running)
            else -> {
                val result = CompletableDeferred<Metadata>()
                inFlight[url] = result
                Lookup.Missing(result)
            }
        }
    }

    private fun cached(url: String): Metadata? {
        val entry = entries[url] ?: return null
        if (entry.lastUsed.elapsedNow() >= expireAfterAccess) {
            entries.remove(url)
            return null
        }

        entry.lastUsed = timeSource.markNow()
        return entry.metadata
    }

    private suspend fun awaitOrNull(result: CompletableDeferred<Metadata>): Metadata? =
        try {
            result.await()
        } catch (_: CancellationException) {
            // Stops here if this caller was canceled too.
            currentCoroutineContext().ensureActive()
            null
        }

    private suspend fun scrapeAndKeep(
        url: String,
        result: CompletableDeferred<Metadata>,
        scrape: suspend () -> Metadata
    ): Metadata {
        val metadata = try {
            scrape()
        } catch (e: Throwable) {
            finish(url, metadata = null)
            result.cancel()
            throw e
        }

        finish(url, metadata)
        result.complete(metadata)
        return metadata
    }

    private fun finish(url: String, metadata: Metadata?) {
        synchronized(lock) {
            if (metadata?.title != null) {
                entries[url] = Entry(metadata, timeSource.markNow())
            }
            inFlight.remove(url)
        }
    }
}
