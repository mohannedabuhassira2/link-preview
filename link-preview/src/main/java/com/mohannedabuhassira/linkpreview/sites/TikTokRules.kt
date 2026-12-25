package com.mohannedabuhassira.linkpreview.sites

import com.mohannedabuhassira.linkpreview.clean.date.isoStringOf
import com.mohannedabuhassira.linkpreview.clean.text.TextCleaner
import com.mohannedabuhassira.linkpreview.page.MetaTags
import com.mohannedabuhassira.linkpreview.page.Page
import okhttp3.HttpUrl
import java.math.BigInteger

/**
 * Rules for TikTok links. TikTok sends its page data only to browsers, so these read og:title and
 * the URL:
 *
 * - The name is in og:title: "Watch the full video now! TikTok · Name" for a video, "Name on
 *   TikTok" for a profile.
 * - The username is the @handle in the URL.
 * - A video's ID holds its upload time in its top 32 bits, in Unix seconds.
 *
 * A video's head has no caption, so it has no description.
 */
internal class TikTokRules(
    private val textCleaner: TextCleaner,
) : SiteRules {
    override fun test(url: HttpUrl): Boolean = isUrlOnDomains(url, DOMAINS)

    override fun author(page: Page): String? =
        authorName(page)?.let(textCleaner::author)

    override fun title(page: Page): String? {
        val authorName = authorName(page) ?: return null
        val username = page.urls.firstNotNullOfOrNull(::username)

        return textCleaner.title(if (username != null) "$authorName (@$username) on TikTok" else authorName)
    }

    override fun publisher(page: Page): String = "TikTok"

    override fun date(page: Page): String? =
        page.urls.firstNotNullOfOrNull(::dateFromVideoId)

    private fun authorName(page: Page): String? {
        val title = page.tags.meta(MetaTags.OG_TITLE) ?: return null
        val name = if (VIDEO_NAME_START in title) {
            title.substringAfter(VIDEO_NAME_START)
        } else {
            title.substringBefore(" on TikTok")
                .substringBefore(" (@")
                .substringBefore(" | TikTok")
        }

        return name.trim().ifEmpty { null }
    }

    /** "temsbaby" in tiktok.com/@temsbaby/…. */
    private fun username(url: HttpUrl): String? =
        url.pathSegments.firstOrNull()
            ?.takeIf { it.startsWith('@') }
            ?.drop(1)
            ?.ifEmpty { null }

    /** The upload time in tiktok.com/@name/video/ID. */
    private fun dateFromVideoId(url: HttpUrl): String? {
        val segments = url.pathSegments
        val id = segments.getOrNull(segments.indexOf(VIDEO_PATH) + 1)
        if (VIDEO_PATH !in segments || id == null || !DIGITS.matches(id)) {
            return null
        }

        val seconds = BigInteger(id).shiftRight(32)
        if (seconds.bitLength() > MAX_SECONDS_BITS) {
            return null
        }

        return isoStringOf(seconds.toLong() * 1000)
    }

    private companion object {
        val DOMAINS = listOf("tiktok.com")

        const val VIDEO_NAME_START = "TikTok · "
        const val VIDEO_PATH = "video"
        val DIGITS = Regex("\\d+")
        const val MAX_SECONDS_BITS = 40
    }
}
