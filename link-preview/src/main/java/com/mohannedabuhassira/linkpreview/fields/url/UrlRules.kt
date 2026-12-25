package com.mohannedabuhassira.linkpreview.fields.url

import com.mohannedabuhassira.linkpreview.clean.url.UrlCleaner
import com.mohannedabuhassira.linkpreview.fields.firstOf
import com.mohannedabuhassira.linkpreview.page.LinkRels
import com.mohannedabuhassira.linkpreview.page.MetaTags
import com.mohannedabuhassira.linkpreview.page.Page

/** The page's own URL, from the first place that has one, else the URL it was fetched from. */
internal class UrlRules(
    private val urlCleaner: UrlCleaner
) {
    fun url(page: Page): String =
        declaredUrl(page) ?: page.url.toString()

    private fun declaredUrl(page: Page): String? {
        val tags = page.tags
        return firstOf(
            { tags.meta(MetaTags.OG_URL) },
            { tags.meta(MetaTags.TWITTER_URL) },
            { tags.link(LinkRels.CANONICAL) },
            { tags.attr(DEFAULT_ALTERNATE, HREF) },
        ) { urlCleaner.clean(it, page.url)?.toString() }
    }

    private companion object {
        const val DEFAULT_ALTERNATE = "link[rel=alternate][hreflang=x-default]"
        const val HREF = "href"
    }
}
