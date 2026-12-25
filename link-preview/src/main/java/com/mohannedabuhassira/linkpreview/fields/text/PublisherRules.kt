package com.mohannedabuhassira.linkpreview.fields.text

import com.mohannedabuhassira.linkpreview.clean.text.TextCleaner
import com.mohannedabuhassira.linkpreview.clean.text.WHITESPACE
import com.mohannedabuhassira.linkpreview.fields.firstOf
import com.mohannedabuhassira.linkpreview.page.JsonLdPaths
import com.mohannedabuhassira.linkpreview.page.MetaTags
import com.mohannedabuhassira.linkpreview.page.Page
import okhttp3.HttpUrl

/**
 * The site's name: one the page declares, kept as it is, else one guessed from its title, kept only
 * when it names the page's site.
 */
internal class PublisherRules(
    private val textCleaner: TextCleaner
) {
    fun publisher(page: Page): String? =
        declaredPublisher(page) ?: guessedPublisher(page)

    private fun declaredPublisher(page: Page): String? {
        val tags = page.tags
        return firstOf(
            { tags.jsonLd(JsonLdPaths.PUBLISHER_NAME) },
            { tags.meta(MetaTags.OG_SITE_NAME) },
            { tags.metaContaining(name = MetaTags.APPLICATION_NAME) },
            { tags.metaContaining(name = MetaTags.APP_TITLE) },
            { tags.metaContaining(property = MetaTags.APP_NAME) },
            { tags.meta(MetaTags.PUBLISHER) },
            { tags.meta(MetaTags.TWITTER_APP_NAME_IPHONE) },
            { tags.meta(MetaTags.TWITTER_APP_NAME_IPAD) },
            { tags.meta(MetaTags.TWITTER_APP_NAME_GOOGLE_PLAY) },
        ) { textCleaner.publisher(it) }
    }

    private fun guessedPublisher(page: Page): String? =
        page.tags.firstText(TITLE, ::publisherFromTitle)
            ?.let(textCleaner::publisher)
            ?.takeIf { namesSite(it, page.url) }

    /**
     * Whether [name] holds the name [url]'s registered domain is under: "The Verge" for theverge.com,
     * "BBC News" for www.bbc.co.uk. A short name like the "x" of x.com must be the whole name.
     * Hosts without a registered domain, such as IP addresses, can't be checked and keep any name.
     */
    private fun namesSite(name: String, url: HttpUrl): Boolean {
        val siteName = url.topPrivateDomain()
            ?.substringBefore('.')
            ?.lettersAndDigits() ?: return true
        val letters = name.lettersAndDigits()
        if (siteName.length < MIN_NAME_TO_CONTAIN) {
            return letters == siteName
        }

        return siteName in letters
    }

    private fun String.lettersAndDigits(): String = lowercase().filter(Char::isLetterOrDigit)

    /** The part of [title] after its last separator, like "The Verge" in "Big story — The Verge". */
    private fun publisherFromTitle(title: String): String? =
        TITLE_SEPARATOR.findAll(title).lastOrNull()?.let { title.substring(it.range.last + 1) }

    private companion object {
        const val TITLE = "title"
        const val MIN_NAME_TO_CONTAIN = 3

        /** "-", "|", "–", "—", "·" or "•" with spaces around it, so the "-" of "Wi-Fi" isn't one. */
        val TITLE_SEPARATOR = Regex("[$WHITESPACE][-|–—·•][$WHITESPACE]+")
    }
}
