package com.mohannedabuhassira.linkpreview.sites

import com.mohannedabuhassira.linkpreview.clean.text.TextCleaner
import com.mohannedabuhassira.linkpreview.fields.firstOf
import com.mohannedabuhassira.linkpreview.page.MetaTags
import com.mohannedabuhassira.linkpreview.page.Page
import okhttp3.HttpUrl

/**
 * Rules for Facebook links. The poster's name is read from og:title, which takes one of three
 * shapes, in any language:
 *
 * - A video or reel: "7.3K views · 122 reactions | caption | name".
 * - A photo: "caption... - name", the caption cut short. A post's document title has the same
 *   shape, followed by " | Facebook".
 * - A post, share link or profile: the name.
 *
 * A page whose name can't be read, such as one behind the login wall, is left to the rules for
 * every page. Facebook's og:locale is the viewer's language, so the page's language isn't read.
 */
internal class FacebookRules(
    private val textCleaner: TextCleaner,
) : SiteRules {
    override fun test(url: HttpUrl): Boolean = isUrlOnDomains(url, DOMAINS)

    /** Facebook's og:locale is the viewer's language, not the post's. */
    override val readsLang: Boolean = false

    override fun author(page: Page): String? = posterName(page)

    override fun title(page: Page): String? =
        posterName(page)?.let { name -> textCleaner.title("$name on Facebook") }

    override fun publisher(page: Page): String = "Facebook"

    private fun posterName(page: Page): String? {
        val ogTitle = page.tags.meta(MetaTags.OG_TITLE)
        return firstOf(
            { ogTitle?.let(::nameAfterCounts) },
            { ogTitle?.let(::nameAfterCaption) },
            { page.tags.documentTitle?.removeSuffix(DOCUMENT_TITLE_SUFFIX)?.let(::nameAfterCaption) },
            { ogTitle?.takeUnless(COUNTS::containsMatchIn) },
        ) { textCleaner.author(it) }
    }

    /** "name" in "counts | caption | name"; the caption may hold " | " itself. */
    private fun nameAfterCounts(title: String): String? {
        val parts = title.split(PART_SEPARATOR)
        if (parts.size < 3 || !COUNTS.containsMatchIn(parts.first())) {
            return null
        }

        return parts.last()
    }

    /** "name" in "caption... - name". */
    private fun nameAfterCaption(title: String): String? =
        CAPTION_THEN_NAME.matchEntire(title)?.groupValues?.get(1)

    private companion object {
        val DOMAINS = listOf("facebook.com", "fb.com", "fb.watch", "fb.me")

        const val PART_SEPARATOR = " | "
        const val DOCUMENT_TITLE_SUFFIX = " | Facebook"

        /** "7.3K views · 122 reactions" at the start: a number, then a " · ". */
        val COUNTS = Regex("^\\d[^|\\n]*·")
        val CAPTION_THEN_NAME = Regex("[\\s\\S]+?(?:\\.\\.\\.|…) - ([\\s\\S]+)")
    }
}
