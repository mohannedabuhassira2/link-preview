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
 * Compares link-preview with unfurl on every link in links.tsv: how long each takes, how much it
 * downloads and what it finds. Each host's links are benchmarked one after another, so no site gets
 * a burst of requests, and up to [HOSTS_AT_ONCE] hosts at the same time, so timings stay fair.
 *
 * Writes results/benchmark.csv, a row per link, and results/summary.csv, a row per library.
 */
fun main(args: Array<String>): Unit = runBlocking {
    val runs = args.firstOrNull()?.toIntOrNull() ?: DEFAULT_RUNS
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
                        benchmark.row(link).also {
                            println("[${done.incrementAndGet()}/${links.size}] ${link.site} ${link.label}")
                        }
                    }
                }
            }
        }
        .awaitAll()
        .flatten()
        .sortedBy { links.indexOf(it.link) }

    Sheets(LIBRARIES).write(rows, File("results"))
    println("Wrote results/benchmark.csv and results/summary.csv")
    // OkHttp's idle connection and dispatcher threads would keep the JVM running.
    exitProcess(0)
}

private const val DEFAULT_RUNS = 3
private const val HOSTS_AT_ONCE = 8
