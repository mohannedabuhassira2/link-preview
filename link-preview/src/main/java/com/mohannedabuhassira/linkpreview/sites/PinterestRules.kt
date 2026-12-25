package com.mohannedabuhassira.linkpreview.sites

import com.mohannedabuhassira.linkpreview.clean.url.ImageUrlCleaner
import com.mohannedabuhassira.linkpreview.page.JsonLdPaths
import com.mohannedabuhassira.linkpreview.page.MetaTags
import com.mohannedabuhassira.linkpreview.page.Page
import okhttp3.HttpUrl

/**
 * Rules for Pinterest links. When og:image is Pinterest's generic share card, the pin's own image
 * is the JSON-LD mainEntity's. Pinterest writes that JSON-LD in the body, past the <head> this
 * reads, so for now the rule finds nothing there and og:image stays.
 */
internal class PinterestRules(
    private val imageUrlCleaner: ImageUrlCleaner
) : SiteRules {
    override fun test(url: HttpUrl): Boolean = isUrlOnDomains(url, DOMAINS)

    override suspend fun image(page: Page): String? {
        val ogImage = page.tags.meta(MetaTags.OG_IMAGE)
        if (ogImage == null || !ogImage.contains(GENERIC_SHARE_CARD)) {
            return null
        }

        return imageUrlCleaner.clean(page.tags.jsonLd(JsonLdPaths.MAIN_ENTITY_IMAGE), page.url)
    }

    private companion object {
        const val GENERIC_SHARE_CARD = "default_open_graph"

        val DOMAINS = listOf(
            "pin.it", "pinterest.at", "pinterest.be", "pinterest.ca", "pinterest.ch", "pinterest.cl",
            "pinterest.co", "pinterest.co.in", "pinterest.co.kr", "pinterest.co.nz", "pinterest.co.uk",
            "pinterest.com", "pinterest.com.au", "pinterest.com.ec", "pinterest.com.mx", "pinterest.com.pe",
            "pinterest.de", "pinterest.dk", "pinterest.es", "pinterest.fr", "pinterest.hu", "pinterest.id",
            "pinterest.ie", "pinterest.in", "pinterest.it", "pinterest.jp", "pinterest.kr", "pinterest.mx",
            "pinterest.nl", "pinterest.nz", "pinterest.pe", "pinterest.ph", "pinterest.pt", "pinterest.ru",
            "pinterest.se", "pinterest.th", "pinterest.tw", "pinterest.uk", "pinterest.vn"
        )
    }
}
