package com.mohannedabuhassira.metascraperlite.generic

import com.mohannedabuhassira.metascraperlite.html.JsonLdPaths
import com.mohannedabuhassira.metascraperlite.html.MetaTags
import com.mohannedabuhassira.metascraperlite.rules.Page
import com.mohannedabuhassira.metascraperlite.text.DateCleaner

/**
 * metascraper-date (metascraper-date/src/index.js): its `date` field, which tries the modified
 * date, then the published date, then any date.
 *
 * Not ported: the separate `datePublished` and `dateModified` fields, which are opt-in.
 */
internal class DateRules(
    private val dateCleaner: DateCleaner,
) {
    fun date(page: Page): String? {
        val tags = page.tags
        return firstOf(
            // dateModifiedRules
            { tags.jsonLd(JsonLdPaths.DATE_MODIFIED) },
            { tags.attr(MODIFIED_TIME, CONTENT) },
            { tags.attr(ITEMPROP_DATE_MODIFIED, CONTENT) },
            // datePublishedRules
            { tags.jsonLd(JsonLdPaths.DATE_PUBLISHED) },
            { tags.jsonLd(JsonLdPaths.DATE_CREATED) },
            { tags.attr(PUBLISHED_TIME, CONTENT) },
            { tags.attr(ITEMPROP_DATE_PUBLISHED, CONTENT) },
            { tags.attr(ITEMPROP_DATE_PUBLISHED, TITLE) },
            { tags.firstText(PUBLISH_CLASS) },
            // dateRules
            { tags.meta(MetaTags.DATE) },
            { tags.attr(ITEMPROP_DATE, CONTENT) },
            { tags.attr(ITEMPROP_DATE, TITLE) },
            { tags.attr(TIME_ITEMPROP_DATE, DATETIME) },
            { tags.attr(TIME_WITH_DATETIME, DATETIME) },
            { tags.firstText(BYLINE_CLASS) },
            { tags.firstText(DATE_ID) },
            { tags.firstText(DATE_CLASS) },
            { tags.firstText(TIME_CLASS) },
        ) { dateCleaner.date(it) }
    }

    private companion object {
        const val CONTENT = "content"
        const val TITLE = "title"
        const val DATETIME = "datetime"

        const val MODIFIED_TIME = "meta[property*=modified_time]"
        const val ITEMPROP_DATE_MODIFIED = "[itemprop*=datemodified]"

        const val PUBLISHED_TIME = "meta[property*=published_time]"
        const val ITEMPROP_DATE_PUBLISHED = "[itemprop=datepublished]"
        const val PUBLISH_CLASS = "[class*=publish]"

        const val ITEMPROP_DATE = "[itemprop*=date]"
        const val TIME_ITEMPROP_DATE = "time[itemprop*=date]"
        const val TIME_WITH_DATETIME = "time[datetime]"
        const val BYLINE_CLASS = "[class*=byline]"
        const val DATE_ID = "[id*=date]"
        const val DATE_CLASS = "[class*=date]"
        const val TIME_CLASS = "[class*=time]"
    }
}
