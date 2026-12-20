package com.mohannedabuhassira.linkpreview.sites

import com.mohannedabuhassira.linkpreview.clean.TextCleaner
import com.mohannedabuhassira.linkpreview.clean.condenseWhitespace
import com.mohannedabuhassira.linkpreview.page.MetaTags
import com.mohannedabuhassira.linkpreview.page.Page
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/**
 * Rules for Facebook links. Facebook writes the poster's name into og:title, in a different form for
 * each kind of page, so the kind is read from the URL first:
 *
 * - A post: og:title is the name.
 * - A reel or video: "1.3M views · 41K reactions | caption | name".
 * - A photo: "name - caption", where the name can itself hold " - ".
 * - A profile or Page: og:title is the name, and og:description repeats it before the follower count
 *   and bio: "NASA. 28,731,814 followers · 61,759 talking about this. Explore the universe…".
 *
 * Other pages, such as events, have no poster's name. Pages behind Facebook's login wall have no
 * og tags at all, and are left to the rules for every page.
 */
internal class FacebookRules(
    private val textCleaner: TextCleaner
) : SiteRules {
    override fun test(url: HttpUrl): Boolean = isUrlOnDomains(url, DOMAINS)

    /** Facebook's og:locale is the viewer's language, not the post's. */
    override val readsLang: Boolean = false

    override fun author(page: Page): String? =
        posterName(page)?.let(textCleaner::author)

    override fun title(page: Page): String? {
        val name = posterName(page) ?: return null

        return textCleaner.title("$name on Facebook")
    }

    /** A profile's description without its name, which the title already has. */
    override fun description(page: Page): String? {
        if (kindOf(page) != Kind.PROFILE) {
            return null
        }

        val name = page.tags.meta(MetaTags.OG_TITLE).orEmpty()
        return page.tags.meta(MetaTags.OG_DESCRIPTION)
            ?.removePrefix("$name$PROFILE_NAME_END")
            ?.let(textCleaner::description)
    }

    override fun publisher(page: Page): String = "Facebook"

    private fun posterName(page: Page): String? {
        val title = page.tags.meta(MetaTags.OG_TITLE) ?: return null

        return when (kindOf(page)) {
            Kind.VIDEO -> nameAfterCountsAndCaption(title)
            Kind.PHOTO -> nameBeforeCaption(title, page.tags.meta(MetaTags.OG_DESCRIPTION))
            Kind.POST, Kind.PROFILE -> title
            null -> null
        }
    }

    /** What the page shows, read from its URL and og:url; null for pages like events. */
    private fun kindOf(page: Page): Kind? {
        val title = page.tags.meta(MetaTags.OG_TITLE) ?: return null

        val description = page.tags.meta(MetaTags.OG_DESCRIPTION).orEmpty()
        val paths = listOfNotNull(
            page.url.pathSegments,
            page.tags.meta(MetaTags.OG_URL)?.toHttpUrlOrNull()?.pathSegments,
        ).map { segments -> segments.filter(String::isNotEmpty) }

        return when {
            paths.any(::isVideo) -> Kind.VIDEO
            paths.any(::isPhoto) -> Kind.PHOTO
            paths.any(::isPost) -> Kind.POST
            paths.any(::isProfile) && description.startsWith("$title$PROFILE_NAME_END") -> Kind.PROFILE
            else -> null
        }
    }

    /** The last part of "1.3M views · 41K reactions | caption | name"; the caption may hold " | ". */
    private fun nameAfterCountsAndCaption(title: String): String? {
        val parts = title.split(PART_SEPARATOR)
        if (parts.size < 3 || !COUNTS.matches(parts.first())) {
            return null
        }

        return parts.last()
    }

    /** "NASA" in "NASA - Our new poster…", found by where [caption] starts in [title]. */
    private fun nameBeforeCaption(title: String, caption: String?): String? {
        if (caption.isNullOrBlank()) {
            return null
        }

        val captionStart = condenseWhitespace(caption).take(CAPTION_START_LENGTH)
        val condensedTitle = condenseWhitespace(title)
        val index = condensedTitle.indexOf("$NAME_SEPARATOR$captionStart")
        if (index <= 0) {
            return null
        }

        return condensedTitle.substring(0, index)
    }

    private fun isVideo(segments: List<String>): Boolean =
        segments.firstOrNull() in VIDEO_ROOTS || segments.hasSegmentFollowedByMore(VIDEOS)

    private fun isPhoto(segments: List<String>): Boolean =
        segments.firstOrNull() in PHOTO_ROOTS || segments.hasSegmentFollowedByMore(PHOTOS)

    private fun isPost(segments: List<String>): Boolean =
        segments.firstOrNull() in POST_ROOTS || segments.hasSegmentFollowedByMore(POSTS)

    /** A name alone, like /NASA or /profile.php?id=…, and not a page of Facebook's own like /events. */
    private fun isProfile(segments: List<String>): Boolean {
        val root = segments.singleOrNull() ?: return false

        return root == PROFILE_PHP || !root.endsWith(PHP) && root !in RESERVED_ROOTS
    }

    private fun List<String>.hasSegmentFollowedByMore(segment: String): Boolean {
        val index = indexOf(segment)

        return index >= 0 && index < lastIndex
    }

    private enum class Kind {
        VIDEO,
        PHOTO,
        POST,
        PROFILE
    }

    private companion object {
        val DOMAINS = listOf("facebook.com", "fb.com", "fb.watch", "fb.me")

        const val PART_SEPARATOR = " | "
        const val NAME_SEPARATOR = " - "
        const val PROFILE_NAME_END = ". "

        /** "1.3M views · 41K reactions", in any language: starts with a number, has a " · ". */
        val COUNTS = Regex("""^\d[^|]*\s·\s[^|]*$""")

        /** Enough of a caption to find it in a title, which may cut it short. */
        const val CAPTION_START_LENGTH = 20

        val VIDEO_ROOTS = setOf("reel", "watch")
        const val VIDEOS = "videos"
        val PHOTO_ROOTS = setOf("photo", "photo.php")
        const val PHOTOS = "photos"
        val POST_ROOTS = setOf("permalink.php", "story.php")
        const val POSTS = "posts"
        const val PROFILE_PHP = "profile.php"
        const val PHP = ".php"
        val RESERVED_ROOTS = setOf("events", "groups", "watch", "reel", "marketplace", "gaming", "share", "login")
    }
}
