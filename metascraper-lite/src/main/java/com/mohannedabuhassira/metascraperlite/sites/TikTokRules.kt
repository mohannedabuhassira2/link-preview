package com.mohannedabuhassira.metascraperlite.sites

import com.mohannedabuhassira.metascraperlite.clean.ImageUrlCleaner
import com.mohannedabuhassira.metascraperlite.clean.TextCleaner
import com.mohannedabuhassira.metascraperlite.clean.isoStringOf
import com.mohannedabuhassira.metascraperlite.page.MetaTags
import com.mohannedabuhassira.metascraperlite.page.Page
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.HttpUrl
import java.math.BigInteger

/**
 * metascraper-tiktok (metascraper-tiktok/src/index.js).
 *
 * Differs: the rules that read the `__UNIVERSAL_DATA_FOR_REHYDRATION__` script search the HTML
 * this has, which ends with the <head>. TikTok serves that script only to browsers, in the body,
 * so for link-preview bots they find nothing and the og:title and URL rules apply.
 */
internal class TikTokRules(
    private val textCleaner: TextCleaner,
    private val imageUrlCleaner: ImageUrlCleaner
) : SiteRules {
    override fun test(url: HttpUrl): Boolean = isUrlOnDomains(url, DOMAINS)

    override fun author(page: Page): String? =
        authorAndUsername(page).authorName
            ?.let(textCleaner::author)

    override fun title(page: Page): String? {
        val (authorName, username) = authorAndUsername(page)
        if (authorName == null) {
            return null
        }

        val title = if (username != null) {
            "$authorName (@$username) on TikTok"
        } else {
            authorName
        }
        return textCleaner.title(title)
    }

    override fun description(page: Page): String? =
        video(page)?.string("desc")
            ?.let(textCleaner::description)

    override suspend fun image(page: Page): String? {
        val video = video(page)
        val candidates = listOf(
            video?.at("video")?.string("originCover"),
            video?.at("video")?.string("cover"),
            user(page)?.string("avatarLarger"),
        )

        return candidates.firstNotNullOfOrNull { imageUrlCleaner.clean(it, page.url) }
    }

    override fun publisher(page: Page): String = "TikTok"

    override fun date(page: Page): String? =
        dateFromVideoId(page.url.toString()) ?: dateFromCreateTime(page)

    private fun authorAndUsername(page: Page): AuthorAndUsername {
        val user = video(page)?.at("author") ?: user(page)
        val nickname = user?.string("nickname")
        if (!nickname.isNullOrEmpty()) {
            return AuthorAndUsername(nickname, user.string("uniqueId")?.ifEmpty { null })
        }

        val username = page.url.toString()
            .split('@')
            .getOrNull(1)
            ?.substringBefore('/')
            ?.ifEmpty { null }
        return AuthorAndUsername(authorNameFromTitle(page), username)
    }

    private fun authorNameFromTitle(page: Page): String? =
        page.tags.meta(MetaTags.OG_TITLE)
            ?.substringBefore(" on TikTok")
            ?.substringBefore(" (@")
            ?.substringBefore(" | TikTok")
            ?.trim()
            ?.ifEmpty { null }

    /** metascraper-tiktok `getTimestampFromId`: the video ID's top 32 bits are Unix seconds. */
    private fun dateFromVideoId(url: String): String? {
        val id = url.split("/video/")
            .getOrNull(1)
            ?.substringBefore('?')
        if (id == null || !DIGITS.matches(id)) {
            return null
        }

        val seconds = BigInteger(id).shiftRight(32)
        if (seconds.bitLength() > MAX_SECONDS_BITS) {
            return null
        }

        return isoStringOf(seconds.toLong() * 1000)
    }

    private fun dateFromCreateTime(page: Page): String? {
        val createTime = (video(page)?.get("createTime") ?: user(page)?.get("createTime"))
            ?.let { it as? JsonPrimitive }
            ?.content
            ?.toDoubleOrNull()
        if (createTime == null || createTime == 0.0) {
            return null
        }

        return isoStringOf((createTime * 1000).toLong())
    }

    private fun video(page: Page): JsonObject? =
        scope(page)?.at("webapp.video-detail")
            ?.at("itemInfo")
            ?.at("itemStruct")

    private fun user(page: Page): JsonObject? =
        scope(page)?.at("webapp.user-detail")
            ?.at("userInfo")
            ?.at("user")

    private fun scope(page: Page): JsonObject? {
        val content = page.tags.script(REHYDRATION_SCRIPT_ID) ?: return null

        return try {
            Json.parseToJsonElement(content).let { it as? JsonObject }
                ?.at("__DEFAULT_SCOPE__")
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    private fun JsonObject.at(key: String): JsonObject? = this[key] as? JsonObject

    private fun JsonObject.string(key: String): String? =
        (this[key] as? JsonPrimitive)
            ?.takeIf(JsonPrimitive::isString)
            ?.content

    private data class AuthorAndUsername(val authorName: String?, val username: String?)

    private companion object {
        val DOMAINS = listOf("tiktok.com")

        const val REHYDRATION_SCRIPT_ID = "__UNIVERSAL_DATA_FOR_REHYDRATION__"

        val DIGITS = Regex("\\d+")
        const val MAX_SECONDS_BITS = 40
    }
}
