package com.mohannedabuhassira.metascraperlite.sites

import com.mohannedabuhassira.metascraperlite.clean.ImageUrlCleaner
import com.mohannedabuhassira.metascraperlite.clean.TextCleaner
import com.mohannedabuhassira.metascraperlite.page.LinkRels
import com.mohannedabuhassira.metascraperlite.page.MetaTags
import com.mohannedabuhassira.metascraperlite.page.Page
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl

/**
 * metascraper-instagram (metascraper-instagram/src/index.js).
 *
 * Differs:
 * - `date`: JavaScript's `new Date("December 8, 2026 GMT")` accepts many formats; this accepts
 *   only "Month D, YYYY", with the month in English, in full or as its first three letters.
 * - `image`: searches the HTML it has, like metascraper, but that HTML ends with the head, and
 *   Instagram's `image_versions2` JSON sits in the body when it's there at all.
 */
internal class InstagramRules(
    private val textCleaner: TextCleaner,
    private val imageUrlCleaner: ImageUrlCleaner
) : SiteRules {
    override fun test(url: HttpUrl): Boolean = isUrlOnDomains(url, DOMAINS)

    override fun author(page: Page): String? =
        page.tags.meta(MetaTags.OG_TITLE)
            ?.substringBefore(" on Instagram")
            ?.let(textCleaner::author)

    override fun date(page: Page): String? {
        val description = page.tags.meta(MetaTags.OG_DESCRIPTION) ?: return null
        val dateText = DATE_IN_DESCRIPTION.find(description)?.groupValues?.get(1) ?: return null

        return toIsoDate(dateText)
    }

    override fun title(page: Page): String? =
        page.tags.meta(MetaTags.TWITTER_TITLE)
            ?.let(textCleaner::title)

    override suspend fun image(page: Page): String? {
        if (!POST_PATH.containsMatchIn(page.url.encodedPath)) {
            return null
        }

        return imageUrlCleaner.clean(firstImageVersion(page.tags.html), page.url)
    }

    override fun logo(page: Page): String? =
        imageUrlCleaner.clean(page.tags.link(LinkRels.APPLE_TOUCH_ICON, sizes = "180x180"), page.url)

    private fun firstImageVersion(html: String): String? {
        val raw = IMAGE_VERSION.find(html)?.groupValues?.get(1) ?: return null

        return try {
            Json.decodeFromString<String>("\"$raw\"")
        } catch (_: SerializationException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    // TODO: Possibly to a util class
    private fun toIsoDate(text: String): String? {
        val match = MONTH_DAY_YEAR.matchEntire(text.trim()) ?: return null
        val (monthName, day, year) = match.destructured

        val month = MONTHS.indexOfFirst { it.startsWith(monthName.lowercase()) && monthName.length >= 3 } + 1
        if (month == 0 || day.toInt() !in 1..31) {
            return null
        }

        return "$year-${month.toString().padStart(2, '0')}-${day.padStart(2, '0')}T00:00:00.000Z"
    }

    private companion object {
        val DOMAINS = listOf("instagram.com")

        val POST_PATH = Regex("/(?:p|reels?|tv|stories)/")
        val IMAGE_VERSION = Regex("\"image_versions2\":\\{\"candidates\":\\[\\{[^\\[]*?\"url\":\"([^\"]+)\"")

        val DATE_IN_DESCRIPTION = Regex("on ([^,]+, \\d{4})")
        val MONTH_DAY_YEAR = Regex("([A-Za-z]+) (\\d{1,2}), (\\d{4})")
        val MONTHS = listOf(
            "january", "february", "march", "april", "may", "june",
            "july", "august", "september", "october", "november", "december",
        )
    }
}
