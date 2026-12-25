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
 * Rules for Instagram links. A post's og:title is "Name on Instagram: …" and its og:description
 * "3,262 likes, 0 comments - handle on December 8, 2026: \"caption\"", or only the caption,
 * depending on the bot that asked. A profile's description tag is "104M Followers, … - Name
 * (@handle) on Instagram: \"bio\"". All of it is in English.
 */
internal class InstagramRules(
    private val textCleaner: TextCleaner,
    private val imageUrlCleaner: ImageUrlCleaner,
) : SiteRules {
    override fun test(url: HttpUrl): Boolean = isUrlOnDomains(url, DOMAINS)

    override fun title(page: Page): String? =
        page.tags.meta(MetaTags.TWITTER_TITLE)
            ?.let(textCleaner::title)

    override fun author(page: Page): String? =
        page.tags.meta(MetaTags.OG_TITLE)
            ?.takeIf { AUTHOR_END in it }
            ?.substringBefore(AUTHOR_END)
            ?.let(textCleaner::author)

    /** The caption or bio quoted after the counts. Text without counts is left to the rules for every page. */
    override fun description(page: Page): String? =
        firstOf(
            { page.tags.meta(MetaTags.OG_DESCRIPTION) },
            { page.tags.meta(MetaTags.DESCRIPTION) },
        ) { description -> QUOTED_AFTER_COUNTS.matchEntire(description)?.groupValues?.get(1)?.let(textCleaner::description) }

    /** "December 8, 2026" in the og:description, as the start of that day in UTC. */
    override fun date(page: Page): String? {
        val description = page.tags.meta(MetaTags.OG_DESCRIPTION) ?: return null
        val (monthName, day, year) = DATE_IN_DESCRIPTION.find(description)?.destructured ?: return null
        val month = MONTHS.indexOf(monthName) + 1

        return isoStringOf("$year-${month.toString().padStart(2, '0')}-${day.padStart(2, '0')}T00:00:00Z")
    }

    /** The 180px apple-touch-icon; the icon tagged 192x192 is really 32x32. */
    override fun logo(page: Page): String? =
        imageUrlCleaner.clean(page.tags.link(LinkRels.APPLE_TOUCH_ICON, sizes = "180x180"), page.url)

    private companion object {
        val DOMAINS = listOf("instagram.com")

        const val AUTHOR_END = " on Instagram"

        /** "1,223 likes: \"caption\"", the closing quote missing when the caption was cut. */
        val QUOTED_AFTER_COUNTS = Regex("\\d[^\"]*?: \"([\\s\\S]*?)\"?\\.?")

        val MONTHS = listOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December",
        )
        val DATE_IN_DESCRIPTION = Regex("\\bon (${MONTHS.joinToString("|")}) (\\d{1,2}), (\\d{4})")
    }
}
