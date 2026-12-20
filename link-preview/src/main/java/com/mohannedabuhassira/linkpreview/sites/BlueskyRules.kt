package com.mohannedabuhassira.linkpreview.sites

import com.mohannedabuhassira.linkpreview.clean.DateCleaner
import com.mohannedabuhassira.linkpreview.clean.ImageUrlCleaner
import com.mohannedabuhassira.linkpreview.clean.TextCleaner
import com.mohannedabuhassira.linkpreview.page.JsonLdPaths
import com.mohannedabuhassira.linkpreview.page.MetaTags
import com.mohannedabuhassira.linkpreview.page.Page
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.HttpUrl

/**
 * Rules for Bluesky links. Bluesky describes the page in JSON-LD: its mainEntity is the post, with
 * its author and images, or the profile's person.
 *
 * A profile's JSON-LD also lists its latest posts, whose dates would otherwise become the
 * profile's date.
 */
internal class BlueskyRules(
    private val textCleaner: TextCleaner,
    private val dateCleaner: DateCleaner,
    private val imageUrlCleaner: ImageUrlCleaner
) : SiteRules {
    override fun test(url: HttpUrl): Boolean = isUrlOnDomains(url, DOMAINS)

    override fun author(page: Page): String? {
        val tags = page.tags
        val name = tags.jsonLd(JsonLdPaths.AUTHOR_NAME) ?: tags.jsonLd(JsonLdPaths.MAIN_ENTITY_NAME)

        return name?.let(textCleaner::author)
    }

    /** The post's first image or the profile's avatar, then og:image. */
    override suspend fun image(page: Page): String? {
        val candidates = listOf(
            mainEntity(page)?.get(IMAGE).firstString(),
            page.tags.meta(MetaTags.OG_IMAGE),
        )

        return candidates.firstNotNullOfOrNull { imageUrlCleaner.clean(it, page.url) }
    }

    override fun publisher(page: Page): String = "Bluesky"

    /** A profile's date is when it was created. */
    override fun date(page: Page): String? {
        if (page.tags.jsonLd(JsonLdPaths.TYPE) != PROFILE_PAGE) {
            return null
        }

        return page.tags.jsonLd(JsonLdPaths.DATE_CREATED)
            ?.let(dateCleaner::date)
    }

    private fun mainEntity(page: Page): JsonObject? = page.tags.jsonLdObject(JsonLdPaths.MAIN_ENTITY)

    /** The text, or an array's first text. */
    private fun JsonElement?.firstString(): String? = when (this) {
        is JsonPrimitive -> takeIf(JsonPrimitive::isString)?.content
        is JsonArray -> firstNotNullOfOrNull { it.firstString() }
        else -> null
    }?.ifEmpty { null }

    private companion object {
        val DOMAINS = listOf("bsky.app")

        const val PROFILE_PAGE = "ProfilePage"
        const val IMAGE = "image"
    }
}
