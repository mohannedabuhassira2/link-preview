package com.mohannedabuhassira.metascraperlite.generic

import com.mohannedabuhassira.metascraperlite.html.LinkRels
import com.mohannedabuhassira.metascraperlite.html.MetaTags
import com.mohannedabuhassira.metascraperlite.rules.Page

/** metascraper-url (metascraper-url/src/index.js). */
internal class UrlRules {

    fun url(page: Page): String {
        val tags = page.tags
        return firstOf(
            { tags.meta(MetaTags.OG_URL) },
            { tags.meta(MetaTags.TWITTER_URL) },
            { tags.link(LinkRels.CANONICAL) },
            { tags.attr(DEFAULT_ALTERNATE, HREF) },
        ) { tags.toUrl(it) } ?: page.url.toString()
    }

    private companion object {
        const val DEFAULT_ALTERNATE = "link[rel=alternate][hreflang=x-default]"
        const val HREF = "href"
    }
}
