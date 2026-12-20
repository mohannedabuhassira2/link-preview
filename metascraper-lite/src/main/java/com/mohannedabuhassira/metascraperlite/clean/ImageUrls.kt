package com.mohannedabuhassira.metascraperlite.clean

import okhttp3.HttpUrl

/**
 * metascraper-helpers `image()`: [value] as an absolute http(s) URL against [pageUrl], or null
 * when it isn't one or points at a video or audio file. Image data URIs pass as they are.
 */
internal fun toImageUrl(value: String?, pageUrl: HttpUrl): String? {
    if (value.isNullOrEmpty()) return null
    if (value.startsWith(DATA_SCHEME, ignoreCase = true)) {
        return value.takeIf { it.startsWith(IMAGE_DATA_SCHEME, ignoreCase = true) }
    }
    val url = pageUrl.resolve(value)?.newBuilder()?.username("")?.password("")?.build() ?: return null
    return url.toString().takeUnless { url.isMediaFile() }
}

/**
 * metascraper-image `isDeclaredImage`, for image tags: [toImageUrl], after rejecting values
 * padded with whitespace and known tracking-pixel URLs.
 */
internal fun toDeclaredImageUrl(value: String?, pageUrl: HttpUrl): String? {
    if (value == null) return null
    val stripped = value.trim { it <= ' ' }
    if (stripped.isEmpty() || stripped.trim() != stripped) return null
    val imageUrl = toImageUrl(stripped, pageUrl) ?: return null
    return imageUrl.takeUnless { url -> BEACON_URLS.any { it.containsMatchIn(url) } }
}

private fun HttpUrl.isMediaFile(): Boolean {
    val extension = pathSegments.lastOrNull()?.substringAfterLast('.', "")?.lowercase()
    return extension in VIDEO_EXTENSIONS || extension in AUDIO_EXTENSIONS
}

private const val DATA_SCHEME = "data:"
private const val IMAGE_DATA_SCHEME = "data:image/"

/** metascraper-image `BEACON_URLS`. */
private val BEACON_URLS = listOf(
    Regex("^https?://fls-[a-z]+\\.amazon\\.[a-z.]+/1/batch/"),
    Regex("^https?://t\\.co/1/i/adsct"),
    Regex("^https?://(?:www\\.)?facebook\\.com/tr/?(?:[?#]|$)"),
    Regex("^https?://bat\\.bing\\.com/action/"),
    Regex("^https?://[^/]+/sbbi/\\?(?:[^#]*&)?sbbpg="),
)

/** The `video-extensions` package metascraper-helpers uses. */
private val VIDEO_EXTENSIONS = setOf(
    "3g2", "3gp", "aaf", "asf", "avchd", "avi", "drc", "flv", "m2v", "m3u8", "m4p", "m4v",
    "mkv", "mng", "mov", "mp2", "mp4", "mpe", "mpeg", "mpg", "mpv", "mxf", "nsv", "ogg", "ogv",
    "qt", "rm", "rmvb", "roq", "svi", "vob", "webm", "wmv", "yuv",
)

/** The `audio-extensions` package metascraper-helpers uses. */
private val AUDIO_EXTENSIONS = setOf(
    "aac", "aiff", "ape", "au", "flac", "gsm", "it", "m3u", "m4a", "mid", "mod", "mp3", "mpa",
    "ogg", "opus", "pls", "ra", "s3m", "sid", "wav", "wma", "xm",
)
