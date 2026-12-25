package com.mohannedabuhassira.linkpreview.benchmark

import kotlin.time.measureTimedValue

/**
 * Runs each library [runs] times on a link, in turns, the order swapping every run so neither
 * always goes first.
 */
internal class LinkBenchmark(
    private val libraries: List<Library>,
    private val runs: Int
) {
    suspend fun warmUp() {
        libraries.forEach { it.fetch(Traffic().client(), WARM_UP_URL) }
    }

    suspend fun row(link: Link): Row {
        val measured = (0 until runs).flatMap { run ->
            val order = if (run % 2 == 0) libraries else libraries.reversed()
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
