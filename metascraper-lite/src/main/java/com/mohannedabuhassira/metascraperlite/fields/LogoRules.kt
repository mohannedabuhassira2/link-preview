package com.mohannedabuhassira.metascraperlite.fields

import com.mohannedabuhassira.metascraperlite.clean.ImageUrlCleaner
import com.mohannedabuhassira.metascraperlite.page.HtmlTags
import com.mohannedabuhassira.metascraperlite.page.JsonLdPaths
import com.mohannedabuhassira.metascraperlite.page.MetaTags
import com.mohannedabuhassira.metascraperlite.page.Page
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull

/**
 * metascraper-logo (metascraper-logo/src/index.js).
 *
 * Not ported: the `filter` option.
 */
internal class LogoRules(
    private val imageUrlCleaner: ImageUrlCleaner
) {

    fun logo(page: Page): String? {
        val tags = page.tags
        return firstOf(
            { tags.meta(MetaTags.OG_LOGO) },
            { tags.attr(META_ITEMPROP_LOGO, CONTENT) },
            { tags.attr(IMG_ITEMPROP_LOGO, SRC) },
            { tags.attr(IMG_IN_ITEMPROP_LOGO, SRC) },
            { squareLogoUrl(tags, JsonLdPaths.BRAND_LOGO) },
            { squareLogoUrl(tags, JsonLdPaths.ORGANIZATION_LOGO) },
            { squareLogoUrl(tags, JsonLdPaths.PLACE_LOGO) },
            { squareLogoUrl(tags, JsonLdPaths.PRODUCT_LOGO) },
            { squareLogoUrl(tags, JsonLdPaths.SERVICE_LOGO) },
            { squareLogoUrl(tags, JsonLdPaths.PUBLISHER_LOGO) },
            { squareLogoUrl(tags, JsonLdPaths.LOGO_URL) },
            { squareLogoUrl(tags, JsonLdPaths.LOGO) },
        ) { imageUrlCleaner.clean(it, page.url) }
    }

    /** metascraper-logo `toLogoUrl`: the logo's url, when its width and height are set and equal. */
    private fun squareLogoUrl(tags: HtmlTags, path: String): String? {
        val logo = tags.jsonLdObject(path) ?: return null
        val width = logo[WIDTH] as? JsonPrimitive ?: return null
        val height = logo[HEIGHT] as? JsonPrimitive ?: return null
        if (!width.isTruthy() || !height.isTruthy() || !width.sameValueAs(height)) {
            return null
        }

        return (logo[URL] as? JsonPrimitive)
            ?.takeIf(JsonPrimitive::isString)
            ?.content
    }

    private fun JsonPrimitive.isTruthy(): Boolean =
        if (isString) {
            content.isNotEmpty()
        } else {
            doubleOrNull?.let { it != 0.0 && !it.isNaN() } ?: (booleanOrNull == true)
        }

    /** lodash `eq`: same type and value. */
    private fun JsonPrimitive.sameValueAs(other: JsonPrimitive): Boolean =
        when {
            isString != other.isString -> false
            isString -> content == other.content
            else -> doubleOrNull != null && doubleOrNull == other.doubleOrNull
        }

    private companion object {
        const val CONTENT = "content"
        const val SRC = "src"
        const val WIDTH = "width"
        const val HEIGHT = "height"
        const val URL = "url"

        const val META_ITEMPROP_LOGO = "meta[itemprop=logo]"
        const val IMG_ITEMPROP_LOGO = "img[itemprop=logo]"
        const val IMG_IN_ITEMPROP_LOGO = "[itemprop=logo] img"
    }
}
