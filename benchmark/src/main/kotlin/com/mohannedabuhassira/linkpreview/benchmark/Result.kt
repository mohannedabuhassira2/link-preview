package com.mohannedabuhassira.linkpreview.benchmark

/** One run of a library on a link. */
internal class Measurement(val millis: Long, val requests: Long, val bytes: Long, val found: Found)

/** A library's runs on one link: the medians of its time, requests and download, and what its first run found. */
internal class Result(
    val millis: Long,
    val requests: Long,
    val bytes: Long,
    val found: Found,
    imageLoads: Boolean
) {
    /** The fields it didn't find; an image that doesn't load counts as missing. */
    val missing: List<String> = buildList {
        if (found.title.isNullOrBlank()) add(TITLE)
        if (found.description.isNullOrBlank()) add(DESCRIPTION)
        if (!imageLoads) add(IMAGE)
    }

    val isComplete: Boolean get() = missing.isEmpty()

    /** Whether it got the page at all: a link it found nothing for was blocked or failed to load. */
    val gotPage: Boolean = listOf(found.title, found.description, found.image).any { !it.isNullOrBlank() }

    companion object {
        const val TITLE = "title"
        const val DESCRIPTION = "description"
        const val IMAGE = "image"
    }
}

/** Every library's result on one link. */
internal class Row(val link: Link, val results: Map<Library, Result>)
