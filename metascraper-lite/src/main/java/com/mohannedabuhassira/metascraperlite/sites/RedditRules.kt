package com.mohannedabuhassira.metascraperlite.sites

import com.mohannedabuhassira.metascraperlite.html.MetaTags
import com.mohannedabuhassira.metascraperlite.rules.Page
import com.mohannedabuhassira.metascraperlite.rules.SiteRules
import com.mohannedabuhassira.metascraperlite.rules.isUrlOnDomains
import com.mohannedabuhassira.metascraperlite.text.TextCleaner
import okhttp3.HttpUrl

/**
 * metascraper-reddit (metascraper-reddit/src/index.js).
 *
 * Differs: `image` is og:image itself; metascraper routes it through Microlink's image proxy
 * (s.microlink.io).
 * Left out on purpose: it would send every image URL to a third party and make
 * images depend on that service.
 */
internal class RedditRules(
    private val textCleaner: TextCleaner
) : SiteRules {
    override fun test(url: HttpUrl): Boolean = isUrlOnDomains(url, DOMAINS)

    override fun title(page: Page): String? {
        val pageDocumentTitle = page.tags.documentTitle
        return pageDocumentTitle?.let(textCleaner::title)
    }

    override fun description(page: Page): String? {
        val pageDescription = page.tags.meta(MetaTags.DESCRIPTION)
        return pageDescription?.let(textCleaner::description)
    }

    override suspend fun image(page: Page): String? {
        val pageHtmlTags = page.tags
        val pageOgImage = pageHtmlTags.meta(MetaTags.OG_IMAGE)
        return pageHtmlTags.toImageUrl(pageOgImage)
    }

    override fun publisher(page: Page): String = "Reddit"

    private companion object {
        val DOMAINS = listOf("reddit.com", "redd.it")
    }
}
