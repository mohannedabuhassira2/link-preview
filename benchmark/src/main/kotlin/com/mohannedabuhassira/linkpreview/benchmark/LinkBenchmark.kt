package com.mohannedabuhassira.linkpreview.benchmark

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.net.InetAddress
import java.net.UnknownHostException
import kotlin.time.measureTimedValue

/**
 * Runs each library [runs] times on a link, in turns. Which library goes first rotates with each
 * link and each run, so none is always the one to meet a site that hasn't cached the page yet.
 * The host's address is looked up before the runs, so none pays the DNS lookup for the others.
 */
internal class LinkBenchmark(
    private val libraries: List<Library>,
    private val runs: Int
) {
    suspend fun warmUp() {
        libraries.forEach { it.fetch(Traffic().client(), WARM_UP_URL) }
    }

    /** The libraries' results on [link], the [index]th link of the benchmark. */
    suspend fun row(link: Link, index: Int): Row {
        lookUpHost(link.url)
        val measured = (0 until runs).flatMap { run ->
            val first = (index + run) % libraries.size
            val order = libraries.drop(first) + libraries.take(first)
            order.map { library -> library to measure(library, link.url) }
        }
        val results = measured.groupBy({ it.first }, { it.second }).mapValues { (_, measurements) -> result(measurements) }

        return Row(link, results)
    }

    private suspend fun measure(library: Library, url: String): Measurement {
        val traffic = Traffic()
        val (found, duration) = measureTimedValue { library.fetch(traffic.client(), url) }

        return Measurement(duration.inWholeMilliseconds, traffic.requests.get(), traffic.bytes.get(), found)
    }

    /** Puts the host's address in the JVM's DNS cache, which every client's lookups go through. */
    private suspend fun lookUpHost(url: String) {
        val host = url.toHttpUrlOrNull()?.host ?: return
        withContext(Dispatchers.IO) {
            try {
                InetAddress.getAllByName(host)
            } catch (e: UnknownHostException) {
                // The libraries will each fail to reach it the same way.
            }
        }
    }

    private suspend fun result(measurements: List<Measurement>): Result {
        val found = measurements.first().found

        return Result(
            millis = measurements.map { it.millis }.median(),
            requests = measurements.map { it.requests }.median(),
            bytes = measurements.map { it.bytes }.median(),
            found = found,
            imageLoads = found.image?.let { ImageChecker.loads(it) } ?: false,
        )
    }

    private companion object {
        const val WARM_UP_URL = "https://example.com/"
    }
}
