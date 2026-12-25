package com.mohannedabuhassira.linkpreview.benchmark

import java.io.File

/** A link to benchmark: a line of links.tsv, which holds a site, a label and a URL separated by tabs. */
internal data class Link(val site: String, val label: String, val url: String) {
    companion object {
        fun readAll(file: File): List<Link> =
            file.readLines().drop(1).filter(String::isNotBlank).map { line ->
                val (site, label, url) = line.split('\t')
                Link(site, label, url)
            }
    }
}
