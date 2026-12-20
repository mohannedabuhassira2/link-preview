package com.mohannedabuhassira.metascraperlite.fields

import com.mohannedabuhassira.metascraperlite.clean.UrlCleaner
import com.mohannedabuhassira.metascraperlite.page.LinkRels
import com.mohannedabuhassira.metascraperlite.page.MetaTags
import com.mohannedabuhassira.metascraperlite.page.Page

/** The page's own URL, from the first place that has one, else the URL it was fetched from. */
internal class UrlRules(
    private val urlCleaner: UrlCleaner
) {

    fun url(page: Page): String {
        val tags = page.tags
        return firstOf(
            { tags.meta(MetaTags.OG_URL) },
            { tags.meta(MetaTags.TWITTER_URL) },
            { tags.link(LinkRels.CANONICAL) },
            { tags.attr(DEFAULT_ALTERNATE, HREF) },
        ) { urlCleaner.clean(it, page.url) } ?: page.url.toString()
    }

    private companion object {
        const val DEFAULT_ALTERNATE = "link[rel=alternate][hreflang=x-default]"
        const val HREF = "href"
    }
}
