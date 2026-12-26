package com.mohannedabuhassira.linkpreview.benchmark

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.io.File
import java.util.concurrent.atomic.AtomicInteger
import kotlin.system.exitProcess

/**
 * Compares link-preview with unfurl and metascraper on every link in links.tsv: how long each takes, how much it
 * downloads and what it finds. Each host's links are benchmarked one after another, so no site gets
 * a burst of requests, and up to [HOSTS_AT_ONCE] hosts at the same time, so timings stay fair.
 *
 * Writes results/benchmark.csv, a row per link, and results/summary.csv, a row per library. Links a
 * library got no page for, because the site blocked it or failed to load, are left out of both, so
 * the sheets compare only pages every library could read; they're listed when the run ends.
 */
fun main(args: Array<String>): Unit = runBlocking {
    val runs = args.firstOrNull()?.toIntOrNull() ?: DEFAULT_RUNS
    check(Metascraper.isInstalled()) { "metascraper isn't installed: run npm install in benchmark/metascraper" }
    val links = Link.readAll(File("links.tsv"))
    val benchmark = LinkBenchmark(LIBRARIES, runs)

    benchmark.warmUp()

    val done = AtomicInteger()
    val hosts = Semaphore(HOSTS_AT_ONCE)
    val rows = links.groupBy { it.url.toHttpUrlOrNull()?.host ?: it.url }.values
        .map { hostLinks ->
            async(Dispatchers.Default) {
                hosts.withPermit {
                    hostLinks.map { link ->
                        benchmark.row(link, links.indexOf(link)).also {
                            println("[${done.incrementAndGet()}/${links.size}] ${link.site} ${link.label}")
                        }
                    }
                }
            }
        }
        .awaitAll()
        .flatten()
        .sortedBy { links.indexOf(it.link) }

    val (fetched, failed) = rows.partition { row -> row.results.values.all { it.gotPage } }
    failed.forEach { row ->
        val without = row.results.filterValues { !it.gotPage }.keys.joinToString { it.name }
        println("Left out ${row.link.url}: no page for $without")
    }

    Sheets(LIBRARIES).write(fetched, File("results"))
    println("Wrote results/benchmark.csv and results/summary.csv")
    // OkHttp's idle connection and dispatcher threads would keep the JVM running.
    exitProcess(0)
}

private const val DEFAULT_RUNS = 3
private const val HOSTS_AT_ONCE = 8
