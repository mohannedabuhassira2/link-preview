package com.mohannedabuhassira.metascraperlite.clean

import okhttp3.HttpUrl

/**
 * Turns an image URL found on a page into an absolute http(s) URL, or null when it can't be a
 * preview image: a video or audio file, a tracking pixel, or an inline `data:` image (which pages
 * use as placeholders).
 */
internal class ImageUrlCleaner(
    private val urlCleaner: UrlCleaner
) {

    fun clean(value: String?, pageUrl: HttpUrl): String? {
        val url = urlCleaner.resolve(value, pageUrl) ?: return null
        if (url.isMediaFile() || url.isTrackingPixel()) {
            return null
        }

        return url.toString()
    }

    private fun HttpUrl.isMediaFile(): Boolean {
        val extension = pathSegments.last()
            .substringAfterLast('.', "")
            .lowercase()
        return extension in MEDIA_EXTENSIONS
    }

    private fun HttpUrl.isTrackingPixel(): Boolean {
        val url = toString()
        return TRACKING_PIXELS.any { it.containsMatchIn(url) }
    }

    private companion object {
        val MEDIA_EXTENSIONS = setOf(
            "mp4", "m4v", "mov", "webm", "mkv", "avi", "wmv", "flv", "mpg", "mpeg", "m3u8", "3gp", "ogv",
            "mp3", "m4a", "aac", "wav", "flac", "ogg", "oga", "opus",
        )

        /** The tracking pixels metascraper-image skips: Amazon, X, Facebook, Bing and `/sbbi/`. */
        val TRACKING_PIXELS = listOf(
            Regex("^https?://fls-[a-z]+\\.amazon\\.[a-z.]+/1/batch/"),
            Regex("^https?://t\\.co/1/i/adsct"),
            Regex("^https?://(?:www\\.)?facebook\\.com/tr/?(?:[?#]|$)"),
            Regex("^https?://bat\\.bing\\.com/action/"),
            Regex("^https?://[^/]+/sbbi/\\?(?:[^#]*&)?sbbpg="),
        )
    }
}
