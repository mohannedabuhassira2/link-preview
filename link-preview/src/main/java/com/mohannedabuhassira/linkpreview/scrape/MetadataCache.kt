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
 */
internal class MetadataCache(
    private val maxSize: Int,
    private val logger: LinkPreviewLogger = LinkPreviewLogger.DEFAULT,
    private val expireAfterAccess: Duration = 24.hours,
    private val timeSource: TimeSource = TimeSource.Monotonic,
) {
    private class Entry(val metadata: Metadata, var lastUsed: TimeMark)

    private val lock = Any()
    private val entries = object : LinkedHashMap<String, Entry>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Entry>): Boolean = size > maxSize
    }
    private val inFlight = mutableMapOf<String, CompletableDeferred<Metadata>>()

    suspend fun getOrElse(url: String, scrape: suspend () -> Metadata): Metadata {
        if (maxSize <= 0) {
            return scrape()
        }

        while (true) {
            val running = synchronized(lock) {
                cached(url)?.let {
                    logger.log("$url: from the cache", null)
                    return it
                }
                inFlight[url]?.also { logger.log("$url: waiting for the scrape already running", null) } ?: run {
                    inFlight[url] = CompletableDeferred()
                    null
                }
            }
            if (running == null) {
                return scrapeAndKeep(url, scrape)
            }

            try {
                return running.await()
            } catch (_: CancellationException) {
                // The scrape we waited for was canceled with its caller: scrape again, unless this
                // caller was canceled too.
                currentCoroutineContext().ensureActive()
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

    private suspend fun scrapeAndKeep(url: String, scrape: suspend () -> Metadata): Metadata {
        val metadata = try {
            scrape()
        } catch (e: Throwable) {
            synchronized(lock) { inFlight.remove(url) }?.cancel()
            throw e
        }

        synchronized(lock) {
            if (metadata.title != null) {
                entries[url] = Entry(metadata, timeSource.markNow())
            }
            inFlight.remove(url)
        }?.complete(metadata)
        return metadata
    }
}
