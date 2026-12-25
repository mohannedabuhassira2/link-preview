package com.mohannedabuhassira.linkpreview.sites

import com.mohannedabuhassira.linkpreview.clean.date.isoStringOf
import com.mohannedabuhassira.linkpreview.clean.text.TextCleaner
import com.mohannedabuhassira.linkpreview.clean.url.ImageUrlCleaner
import com.mohannedabuhassira.linkpreview.fields.firstOf
import com.mohannedabuhassira.linkpreview.page.LinkRels
import com.mohannedabuhassira.linkpreview.page.MetaTags
import com.mohannedabuhassira.linkpreview.page.Page
import okhttp3.HttpUrl

/**
 * Rules for Instagram links. Instagram writes its tags in English, in these shapes:
 *
 * - A post's og:title: `Name on Instagram: "caption"`.
 * - A post's og:description: `3,262 likes, 0 comments - handle on December 8, 2026: "caption"`, or
 *   only the caption, depending on the bot that asked.
 * - A profile's description: `104M Followers, 2 Following - Name (@handle) on Instagram: "bio"`.
 */
internal class InstagramRules(
    private val textCleaner: TextCleaner,
    private val imageUrlCleaner: ImageUrlCleaner
) : SiteRules {
    override fun test(url: HttpUrl): Boolean = isUrlOnDomains(url, DOMAINS)

    override fun title(page: Page): String? =
        page.tags.meta(MetaTags.TWITTER_TITLE)?.let(textCleaner::title)

    override fun author(page: Page): String? {
        val ogTitle = page.tags.meta(MetaTags.OG_TITLE) ?: return null
        if (ON_INSTAGRAM !in ogTitle) {
            return null
        }

        return textCleaner.author(ogTitle.substringBefore(ON_INSTAGRAM))
    }

    /** The caption or bio quoted after the counts. Text without counts is left to the rules for every page. */
    override fun description(page: Page): String? =
        firstOf(
            { page.tags.meta(MetaTags.OG_DESCRIPTION) },
            { page.tags.meta(MetaTags.DESCRIPTION) },
        ) { description ->
            quotedAfterCounts(description)?.let(textCleaner::description)
        }

    /** "December 8, 2026" in a post's og:description, as the start of that day in UTC. */
    override fun date(page: Page): String? {
        val description = page.tags.meta(MetaTags.OG_DESCRIPTION) ?: return null
        val match = DATE_IN_DESCRIPTION.find(description) ?: return null
        val (monthName, day, year) = match.destructured
        val month = MONTHS.indexOf(monthName) + 1

        return isoStringOf("$year-${twoDigits(month)}-${twoDigits(day.toInt())}T00:00:00Z")
    }

    override fun logoUrl(page: Page): String? =
        imageUrlCleaner.clean(page.tags.link(LinkRels.APPLE_TOUCH_ICON, sizes = "180x180"), page.url)

    private fun quotedAfterCounts(description: String): String? =
        QUOTED_AFTER_COUNTS.matchEntire(description)?.groupValues?.get(1)

    private fun twoDigits(number: Int): String = number.toString().padStart(2, '0')

    private companion object {
        val DOMAINS = listOf("instagram.com")

        const val ON_INSTAGRAM = " on Instagram"

        /**
         * Counts (from the first digit), then `: "`, then the quoted text. The closing quote is
         * missing when Instagram cut the caption short.
         */
        val QUOTED_AFTER_COUNTS = Regex("\\d[^\"]*?: \"([\\s\\S]*?)\"?\\.?")

        val MONTHS = listOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December",
        )

        /** "on December 8, 2026". */
        val DATE_IN_DESCRIPTION = Regex("\\bon (${MONTHS.joinToString("|")}) (\\d{1,2}), (\\d{4})")
    }
}
