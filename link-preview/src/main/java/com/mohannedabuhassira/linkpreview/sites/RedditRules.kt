package com.mohannedabuhassira.linkpreview.sites

import com.mohannedabuhassira.linkpreview.clean.text.TextCleaner
import com.mohannedabuhassira.linkpreview.clean.url.ImageUrlCleaner
import com.mohannedabuhassira.linkpreview.page.MetaTags
import com.mohannedabuhassira.linkpreview.page.Page
import okhttp3.HttpUrl

/** Rules for Reddit links. */
internal class RedditRules(
    private val textCleaner: TextCleaner,
    private val imageUrlCleaner: ImageUrlCleaner
) : SiteRules {
    override fun test(url: HttpUrl): Boolean = isUrlOnDomains(url, DOMAINS)

    override fun title(page: Page): String? =
        page.tags.documentTitle?.let(textCleaner::title)

    override fun description(page: Page): String? =
        page.tags.meta(MetaTags.DESCRIPTION)?.let(textCleaner::description)

    override suspend fun imageUrl(page: Page): String? =
        imageUrlCleaner.clean(page.tags.meta(MetaTags.OG_IMAGE), page.url)

    override fun siteName(page: Page): String = "Reddit"

    private companion object {
        val DOMAINS = listOf("reddit.com", "redd.it")
    }
}
