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
        return imageUrlCleaner.clean(pageOgImage, page.url)
    }

    override fun publisher(page: Page): String = "Reddit"

    private companion object {
        val DOMAINS = listOf("reddit.com", "redd.it")
    }
}
