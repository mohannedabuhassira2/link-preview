package com.mohannedabuhassira.linkpreview.sites

import com.mohannedabuhassira.linkpreview.clean.date.DateCleaner
import com.mohannedabuhassira.linkpreview.clean.text.TextCleaner
import com.mohannedabuhassira.linkpreview.clean.url.ImageUrlCleaner
import com.mohannedabuhassira.linkpreview.clean.url.UrlCleaner
import com.mohannedabuhassira.linkpreview.page.JsonLdPaths
import com.mohannedabuhassira.linkpreview.page.LinkRels
import com.mohannedabuhassira.linkpreview.page.MetaTags
import com.mohannedabuhassira.linkpreview.page.Page
import okhttp3.HttpUrl

/** Rules for X links. Links in a post's text are kept as written. */
internal class XRules(
    private val textCleaner: TextCleaner,
    private val dateCleaner: DateCleaner,
    private val urlCleaner: UrlCleaner,
    private val imageUrlCleaner: ImageUrlCleaner
) : SiteRules {
    override fun test(url: HttpUrl): Boolean = isUrlOnDomains(url, DOMAINS)

    override fun url(page: Page): String? =
        urlCleaner.clean(page.tags.link(LinkRels.CANONICAL), page.url)?.toString()

    override fun author(page: Page): String? =
        page.tags.meta(MetaTags.OG_TITLE)
            ?.toAuthorName()
            ?.let(textCleaner::author)

    /** The handle is og:title's, as typed by its owner, when it's the URL's in any case. */
    override fun title(page: Page): String? {
        val urlUsername = profileUsername(page.url) ?: return null
        val ogTitle = page.tags.meta(MetaTags.OG_TITLE)
        val username = ogTitle?.toHandle()?.takeIf { it.equals(urlUsername, ignoreCase = true) } ?: urlUsername

        val authorName = ogTitle?.toAuthorName()
        val title = if (authorName != null) {
            "$authorName (@$username) on X"
        } else {
            "@$username on X"
        }
        return textCleaner.title(title)
    }

    override fun description(page: Page): String? {
        val tags = page.tags
        val description = tags.jsonLd(JsonLdPaths.MAIN_ENTITY_DESCRIPTION)
            ?: tags.meta(MetaTags.OG_DESCRIPTION)
            ?: tags.meta(MetaTags.OG_TITLE)?.toPostText()
        return description?.let(textCleaner::description)
    }

    override suspend fun image(page: Page): String? {
        val tags = page.tags
        val image = tags.jsonLd(JsonLdPaths.MAIN_ENTITY_IMAGE)
            ?: tags.attr(VIDEO, POSTER)
            ?: tags.attr(POST_PHOTO, SRC)
            ?: tags.attr(LINK_CARD_IMAGE, SRC)
            ?: tags.meta(MetaTags.OG_IMAGE)
        return imageUrlCleaner.clean(image?.toLargeProfileImage(), page.url)
    }

    override fun date(page: Page): String? {
        val parts = page.url.encodedPathSegments
        val username = parts[0].lowercase()
        val isStatus = parts.getOrNull(1) == STATUS

        val date = if (isStatus) {
            val statusId = parts.getOrNull(2)
            page.tags.attr("a[href*=\"/status/$statusId\"] time", DATETIME)
                ?: page.tags.attr(ARTICLE_TIME, DATETIME)
                ?: page.tags.attr(TIME, DATETIME)
        } else {
            page.tags.attrs("a[href*=\"/$username/status/\"] time", DATETIME).maxOrNull()
        }
        return date?.let(dateCleaner::date)
    }

    override fun publisher(page: Page): String = "X"

    private fun profileUsername(url: HttpUrl): String? {
        val username = url.encodedPathSegments[0]
        val page = url.encodedPathSegments.getOrNull(1)
        if (!USERNAME_REGEX.matches(username)) {
            return null
        }
        if (username.lowercase() in RESERVED_ROUTES) {
            return null
        }
        if (page?.lowercase() in LEGAL_PAGES) {
            return null
        }

        return username
    }

    /** "NASA" in "NASA (@NASA) on X". */
    private fun String.toHandle(): String? =
        substringAfter(" (@", "").substringBefore(")").ifEmpty { null }

    private fun String.toAuthorName(): String? =
        substringBefore(" on X:")
            .substringBefore(" (@")
            .trim()
            .takeIf { it.isNotEmpty() }

    private fun String.toPostText(): String? {
        if (!contains(POST_TEXT_START)) {
            return null
        }

        var text = substringAfter(POST_TEXT_START)
            .substringBefore(POST_TEXT_START)
            .substringBefore(POST_TEXT_END)

        val urls = URL_REGEX.findAll(text)
            .map { it.value }
            .toList()
        if (urls.size > 1) {
            val lastUrl = urls.last()
            if (text.endsWith(lastUrl)) {
                text = text.replaceFirst(lastUrl, "").trim()
            }
        }

        return text.ifEmpty { null }
    }

    private fun String.toLargeProfileImage(): String =
        if (endsWith(SMALL_AVATAR_SUFFIX)) {
            replaceFirst(SMALL_AVATAR_SUFFIX, LARGE_AVATAR_SUFFIX)
        } else {
            this
        }

    private companion object {
        val DOMAINS = listOf("twitter.com", "x.com")

        val USERNAME_REGEX = Regex("[A-Za-z0-9_]{1,15}")
        val RESERVED_ROUTES = setOf(
            "about", "account", "compose", "explore", "hashtag", "help", "home", "i",
            "intent", "login", "logout", "messages", "notifications", "privacy", "search",
            "settings", "share", "signup", "subscription", "tos"
        )
        val LEGAL_PAGES = setOf("privacy", "tos")

        const val POST_TEXT_START = " on X: \""
        const val POST_TEXT_END = "\" / X"

        /** Links in a post's text: "http(s)://…" and "www.…" up to the next space. */
        val URL_REGEX = Regex("""(?:https?://|www\.)\S+""", RegexOption.IGNORE_CASE)

        const val VIDEO = "video"
        const val POSTER = "poster"
        const val POST_PHOTO = "[data-testid=tweetPhoto] img"
        const val LINK_CARD_IMAGE = "[data-testid=card.layoutLarge.media] img"
        const val SRC = "src"

        const val STATUS = "status"
        const val ARTICLE_TIME = "article time"
        const val TIME = "time"
        const val DATETIME = "datetime"

        const val SMALL_AVATAR_SUFFIX = "_200x200.jpg"
        const val LARGE_AVATAR_SUFFIX = "_400x400.jpg"
    }
}
