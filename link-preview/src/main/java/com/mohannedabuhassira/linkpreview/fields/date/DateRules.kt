package com.mohannedabuhassira.linkpreview.fields.date

import com.mohannedabuhassira.linkpreview.clean.date.DateCleaner
import com.mohannedabuhassira.linkpreview.fields.firstOf
import com.mohannedabuhassira.linkpreview.page.HtmlTags
import com.mohannedabuhassira.linkpreview.page.JsonLdPaths
import com.mohannedabuhassira.linkpreview.page.MetaTags
import com.mohannedabuhassira.linkpreview.page.Page

/** The page's date: the modified date, then the published date, then any date. */
internal class DateRules(
    private val dateCleaner: DateCleaner
) {
    fun date(page: Page): String? =
        modifiedDate(page.tags) ?: publishedDate(page.tags) ?: anyDate(page.tags)

    private fun modifiedDate(tags: HtmlTags): String? =
        firstDate(
            { tags.jsonLd(JsonLdPaths.DATE_MODIFIED) },
            { tags.attr(MODIFIED_TIME, CONTENT) },
            { tags.attr(ITEMPROP_DATE_MODIFIED, CONTENT) },
        )

    private fun publishedDate(tags: HtmlTags): String? =
        firstDate(
            { tags.jsonLd(JsonLdPaths.DATE_PUBLISHED) },
            { tags.jsonLd(JsonLdPaths.DATE_CREATED) },
            { tags.attr(PUBLISHED_TIME, CONTENT) },
            { tags.attr(ITEMPROP_DATE_PUBLISHED, CONTENT) },
            { tags.attr(ITEMPROP_DATE_PUBLISHED, TITLE) },
        )

    /** A date the page doesn't say is the modified or published one. */
    private fun anyDate(tags: HtmlTags): String? =
        firstDate(
            { tags.meta(MetaTags.DATE) },
            { tags.attr(ITEMPROP_DATE, CONTENT) },
            { tags.attr(ITEMPROP_DATE, TITLE) },
        )

    private fun firstDate(vararg steps: () -> String?): String? =
        firstOf(*steps) {
            dateCleaner.date(it)
        }

    private companion object {
        const val CONTENT = "content"
        const val TITLE = "title"

        const val MODIFIED_TIME = "meta[property*=modified_time]"
        const val ITEMPROP_DATE_MODIFIED = "[itemprop*=datemodified]"

        const val PUBLISHED_TIME = "meta[property*=published_time]"
        const val ITEMPROP_DATE_PUBLISHED = "[itemprop=datepublished]"

        const val ITEMPROP_DATE = "[itemprop*=date]"
    }
}
