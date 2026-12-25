package com.mohannedabuhassira.linkpreview.benchmark

import com.mohannedabuhassira.linkpreview.LinkPreview
import com.mohannedabuhassira.linkpreview.LinkPreviewLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import me.saket.unfurl.UnfurlLogger
import me.saket.unfurl.Unfurler
import okhttp3.Call
import okhttp3.EventListener
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.File
import java.io.IOException
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlin.system.exitProcess
import kotlin.time.measureTimedValue

/**
 * Compares link-preview with unfurl on every link in links.tsv: how long each takes, how much it
 * downloads and what it finds. Each library runs [DEFAULT_RUNS] times per link, in turns, each run
 * on a new OkHttp client so neither reuses the other's connections. Sites are benchmarked at the
 * same time, and each site's links one after another, so no site gets a burst of requests.
 *
 * Writes results/benchmark.csv, a row per link, and results/summary.csv, a row per library.
 *
 * Run with `./gradlew :benchmark:run`, or `./gradlew :benchmark:run --args="5"` for 5 runs a link.
 */
fun main(args: Array<String>): Unit = runBlocking {
    val runs = args.firstOrNull()?.toIntOrNull() ?: DEFAULT_RUNS
    val links = File("links.tsv").readLines().drop(1).filter(String::isNotBlank).map { line ->
        val (site, label, url) = line.split('\t')
        Link(site, label, url)
    }
    val libraries = listOf(LinkPreviewLibrary, UnfurlLibrary)

    libraries.forEach { it.fetch(WARM_UP_URL, Traffic()) }

    val done = AtomicInteger()
    val rows = links.groupBy { it.site }.values
        .map { siteLinks ->
            async(Dispatchers.Default) {
                siteLinks.map { link ->
                    row(link, runs, libraries).also {
                        println("[${done.incrementAndGet()}/${links.size}] ${link.site} ${link.label}")
                    }
                }
            }
        }
        .awaitAll()
        .flatten()

    File("results").mkdirs()
    File("results/benchmark.csv").writeText(benchmarkCsv(rows, libraries))
    File("results/summary.csv").writeText(summaryCsv(rows, libraries))
    println("Wrote results/benchmark.csv and results/summary.csv")
    // OkHttp's idle connection and dispatcher threads would keep the JVM running.
    exitProcess(0)
}

private suspend fun row(link: Link, runs: Int, libraries: List<Library>): Row {
    val measured = (0 until runs).flatMap { run ->
        val order = if (run % 2 == 0) libraries else libraries.reversed()
        order.map { library -> library to measure(library, link.url) }
    }
    return Row(link, libraries.associateWith { library -> combine(measured.filter { it.first == library }.map { it.second }) })
}

private const val DEFAULT_RUNS = 3
private const val WARM_UP_URL = "https://example.com/"
private const val APP = "LinkPreviewBenchmark/1.0"

data class Link(val site: String, val label: String, val url: String)

/** What a library found for a link. */
data class Found(val title: String?, val description: String?, val image: String?)

data class Measurement(val millis: Long, val requests: Int, val bytes: Long, val found: Found)

/** A library's runs on one link: the median time and download, and what its first run found. */
data class Result(val millis: Long, val requests: Int, val bytes: Long, val found: Found, val imageLoads: Boolean)

data class Row(val link: Link, val results: Map<Library, Result>)

interface Library {
    val name: String
    suspend fun fetch(url: String, traffic: Traffic): Found
}

object LinkPreviewLibrary : Library {
    override val name = "link-preview"

    override suspend fun fetch(url: String, traffic: Traffic): Found {
        val metadata = LinkPreview(client(traffic), logger = LinkPreviewLogger.NONE).scrape(url)
        return Found(metadata.title, metadata.description, metadata.imageUrl)
    }
}

object UnfurlLibrary : Library {
    override val name = "unfurl"

    override suspend fun fetch(url: String, traffic: Traffic): Found {
        val result = Unfurler(httpClient = client(traffic), logger = UnfurlLogger.noOp()).unfurl(url)
        return Found(result?.title, result?.description, result?.thumbnail?.toString())
    }
}

/** Counts every request a client makes, and the bytes it receives: headers, and bodies as sent. */
class Traffic : EventListener() {
    val requests = AtomicInteger()
    val bytes = AtomicLong()

    override fun requestHeadersStart(call: Call) {
        requests.incrementAndGet()
    }

    override fun responseHeadersEnd(call: Call, response: Response) {
        bytes.addAndGet(response.headers.byteCount())
    }

    override fun responseBodyEnd(call: Call, byteCount: Long) {
        bytes.addAndGet(byteCount)
    }
}

private fun client(traffic: Traffic): OkHttpClient =
    OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .eventListener(traffic)
        .build()

private suspend fun measure(library: Library, url: String): Measurement {
    val traffic = Traffic()
    val (found, duration) = measureTimedValue { library.fetch(url, traffic) }
    return Measurement(duration.inWholeMilliseconds, traffic.requests.get(), traffic.bytes.get(), found)
}

private suspend fun combine(measurements: List<Measurement>): Result {
    val first = measurements.first()
    return Result(
        millis = measurements.map { it.millis }.median(),
        requests = measurements.map { it.requests.toLong() }.median().toInt(),
        bytes = measurements.map { it.bytes }.median(),
        found = first.found,
        imageLoads = first.found.image?.let { imageLoads(it) } ?: false,
    )
}

private fun List<Long>.median(): Long = sorted()[size / 2]

private val checkClient = OkHttpClient.Builder().callTimeout(10, TimeUnit.SECONDS).build()

/**
 * Whether [url] loads as an image for a client that isn't a link-preview bot, as an app's image loader
 * that sends its own user agent: some hosts, such as Wikimedia's, refuse HTTP libraries' default ones.
 */
private suspend fun imageLoads(url: String): Boolean {
    val httpUrl = url.toHttpUrlOrNull() ?: return false
    val request = Request.Builder().url(httpUrl).header("Range", "bytes=0-0").header("User-Agent", APP).build()

    return withContext(Dispatchers.IO) {
        try {
            checkClient.newCall(request).execute().use { response ->
                response.isSuccessful && response.body.contentType()?.type == "image"
            }
        } catch (_: IOException) {
            false
        }
    }
}

private fun benchmarkCsv(rows: List<Row>, libraries: List<Library>): String {
    val header = listOf("site", "label", "url") + libraries.flatMap { library ->
        listOf("ms", "requests", "KB", "fields", "title", "description", "image", "image loads")
            .map { "${library.name} $it" }
    }
    val lines = rows.map { row ->
        listOf(row.link.site, row.link.label, row.link.url) + libraries.flatMap { library ->
            val result = row.results.getValue(library)
            listOf(
                result.millis.toString(),
                result.requests.toString(),
                kilobytes(result.bytes),
                fields(result).toString(),
                result.found.title.orEmpty(),
                result.found.description.orEmpty(),
                result.found.image.orEmpty(),
                if (result.found.image == null) "" else result.imageLoads.toString(),
            )
        }
    }

    return (listOf(header) + lines).joinToString("\n", postfix = "\n") { cells -> cells.joinToString(",", transform = ::csvCell) }
}

private fun summaryCsv(rows: List<Row>, libraries: List<Library>): String {
    val header = listOf(
        "library", "links", "median ms", "p90 ms", "total s", "median KB", "total KB", "requests",
        "with title", "with description", "with image", "image loads", "all 3 fields",
    )
    val lines = libraries.map { library ->
        val results = rows.map { it.results.getValue(library) }
        val millis = results.map { it.millis }.sorted()
        listOf(
            library.name,
            results.size.toString(),
            millis.median().toString(),
            millis[(millis.size * 9 / 10).coerceAtMost(millis.lastIndex)].toString(),
            "%.1f".format(Locale.US, millis.sum() / 1000.0),
            kilobytes(results.map { it.bytes }.median()),
            kilobytes(results.sumOf { it.bytes }),
            results.sumOf { it.requests }.toString(),
            results.count { it.found.title != null }.toString(),
            results.count { it.found.description != null }.toString(),
            results.count { it.found.image != null }.toString(),
            results.count { it.imageLoads }.toString(),
            results.count { fields(it) == 3 }.toString(),
        )
    }

    return (listOf(header) + lines).joinToString("\n", postfix = "\n") { cells -> cells.joinToString(",", transform = ::csvCell) }
}

/** How many of title, description and a loading image a library found. */
private fun fields(result: Result): Int =
    listOf(!result.found.title.isNullOrBlank(), !result.found.description.isNullOrBlank(), result.imageLoads).count { it }

private fun kilobytes(bytes: Long): String = "%.1f".format(Locale.US, bytes / 1024.0)

private fun csvCell(value: String): String {
    val oneLine = value.replace(Regex("\\s+"), " ").trim()
    return if (oneLine.any { it == ',' || it == '"' }) "\"${oneLine.replace("\"", "\"\"")}\"" else oneLine
}
