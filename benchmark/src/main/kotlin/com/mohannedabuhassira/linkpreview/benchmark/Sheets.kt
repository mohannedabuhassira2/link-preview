package com.mohannedabuhassira.linkpreview.benchmark

import com.mohannedabuhassira.linkpreview.benchmark.Result.Companion.DESCRIPTION
import com.mohannedabuhassira.linkpreview.benchmark.Result.Companion.IMAGE
import com.mohannedabuhassira.linkpreview.benchmark.Result.Companion.TITLE
import java.io.File
import java.util.Locale

/** Writes the results: benchmark.csv, a row per link, and summary.csv, a row per library. */
internal class Sheets(private val libraries: List<Library>) {
    fun write(rows: List<Row>, directory: File) {
        directory.mkdirs()
        File(directory, "benchmark.csv").writeText(benchmark(rows).toString())
        File(directory, "summary.csv").writeText(summary(rows).toString())
    }

    private fun benchmark(rows: List<Row>) = Csv(
        header = listOf("site", "label", "url") + libraries.flatMap { library ->
            listOf("ms", "KB", "missing", TITLE, DESCRIPTION, IMAGE).map { "${library.name} $it" }
        },
        lines = rows.map { row ->
            listOf(row.link.site, row.link.label, row.link.url) + libraries.flatMap { library ->
                val result = row.results.getValue(library)
                listOf(
                    result.millis.toString(),
                    kilobytes(result.bytes),
                    result.missing.joinToString(" "),
                    result.found.title.orEmpty(),
                    result.found.description.orEmpty(),
                    result.found.image.orEmpty(),
                )
            }
        },
    )

    private fun summary(rows: List<Row>) = Csv(
        header = listOf(
            "library", "median ms", "p90 ms", "median KB", "requests",
            "with title", "with description", "with image", "complete",
        ),
        lines = libraries.map { library ->
            val results = rows.map { it.results.getValue(library) }
            val millis = results.map { it.millis }
            listOf(
                library.name,
                millis.median().toString(),
                millis.percentile(90).toString(),
                kilobytes(results.map { it.bytes }.median()),
                results.sumOf { it.requests }.toString(),
                results.count { TITLE !in it.missing }.toString(),
                results.count { DESCRIPTION !in it.missing }.toString(),
                results.count { IMAGE !in it.missing }.toString(),
                results.count { it.isComplete }.toString(),
            )
        },
    )

    private fun kilobytes(bytes: Long): String = "%.1f".format(Locale.US, bytes / 1024.0)
}
