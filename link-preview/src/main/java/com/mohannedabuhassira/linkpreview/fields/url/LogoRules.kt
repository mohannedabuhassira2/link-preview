package com.mohannedabuhassira.linkpreview.fields.url

import com.mohannedabuhassira.linkpreview.clean.url.ImageUrlCleaner
import com.mohannedabuhassira.linkpreview.fields.firstOf
import com.mohannedabuhassira.linkpreview.page.HtmlTags
import com.mohannedabuhassira.linkpreview.page.JsonLdPaths
import com.mohannedabuhassira.linkpreview.page.LinkRels
import com.mohannedabuhassira.linkpreview.page.MetaTags
import com.mohannedabuhassira.linkpreview.page.Page
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * The site's logo, from the first place that has one: a logo the page declares, else its touch
 * icon or favicon, which nearly every site's `<head>` links to.
 */
internal class LogoRules(
    private val imageUrlCleaner: ImageUrlCleaner
) {
    fun logoUrl(page: Page): String? =
        declaredLogo(page) ?: squareJsonLdLogo(page) ?: icon(page)

    private fun declaredLogo(page: Page): String? =
        firstLogo(
            page,
            { page.tags.meta(MetaTags.OG_LOGO) },
            { page.tags.attr(META_ITEMPROP_LOGO, CONTENT) },
        )

    /** A JSON-LD logo counts only when it's square, as a wide wordmark doesn't fit a preview's icon. */
    private fun squareJsonLdLogo(page: Page): String? =
        firstLogo(
            page,
            { squareLogoUrl(page.tags, JsonLdPaths.BRAND_LOGO) },
            { squareLogoUrl(page.tags, JsonLdPaths.ORGANIZATION_LOGO) },
            { squareLogoUrl(page.tags, JsonLdPaths.PLACE_LOGO) },
            { squareLogoUrl(page.tags, JsonLdPaths.PRODUCT_LOGO) },
            { squareLogoUrl(page.tags, JsonLdPaths.SERVICE_LOGO) },
            { squareLogoUrl(page.tags, JsonLdPaths.PUBLISHER_LOGO) },
            { squareLogoUrl(page.tags, JsonLdPaths.LOGO_URL) },
            { squareLogoUrl(page.tags, JsonLdPaths.LOGO) },
        )

    /** The touch icon first, as it's big and square, then the favicon; the biggest of each. */
    private fun icon(page: Page): String? =
        firstLogo(
            page,
            { page.tags.biggestLink(LinkRels.APPLE_TOUCH_ICON) },
            { page.tags.biggestLink(LinkRels.ICON) },
            { page.tags.biggestLink(LinkRels.SHORTCUT_ICON) },
        )

    private fun firstLogo(page: Page, vararg steps: () -> String?): String? =
        firstOf(*steps) {
            imageUrlCleaner.clean(it, page.url)
        }

    /** The logo's URL, when its width and height are the same positive number. */
    private fun squareLogoUrl(tags: HtmlTags, path: String): String? {
        val logo = tags.jsonLdObject(path) ?: return null
        val width = logo.number(WIDTH) ?: return null
        if (width <= 0 || width != logo.number(HEIGHT)) {
            return null
        }

        return (logo[URL] as? JsonPrimitive)?.takeIf { it.isString }?.content
    }

    /** The value at [key] as a number, whether the page wrote it as 512 or "512". */
    private fun JsonObject.number(key: String): Double? = (this[key] as? JsonPrimitive)?.content?.toDoubleOrNull()

    private companion object {
        const val CONTENT = "content"
        const val WIDTH = "width"
        const val HEIGHT = "height"
        const val URL = "url"

        const val META_ITEMPROP_LOGO = "meta[itemprop=logo]"
    }
}
