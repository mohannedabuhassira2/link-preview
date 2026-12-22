package com.mohannedabuhassira.linkpreview.fields

import com.mohannedabuhassira.linkpreview.clean.TextCleaner
import com.mohannedabuhassira.linkpreview.clean.Whitespace
import com.mohannedabuhassira.linkpreview.page.JsonLdPaths
import com.mohannedabuhassira.linkpreview.page.MetaTags
import com.mohannedabuhassira.linkpreview.page.Page
import okhttp3.HttpUrl

/**
 * The site's name, from the first place that has one. Names the page declares are kept as they are;
 * names guessed from its logo, brand link or title are kept only when they name the page's site.
 */
internal class PublisherRules(
    private val textCleaner: TextCleaner,
) {
    fun publisher(page: Page): String? {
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
            ?: guessedPublisher(page)
    }

    private fun guessedPublisher(page: Page): String? {
        val tags = page.tags
        return firstOf(
            { tags.firstText(LOGO_ID) },
            { tags.firstText(LOGO_CLASS) },
            { tags.firstText(BRAND_LINK) },
            { tags.attr(LOGO_LINK_IMAGE, ALT) },
            { tags.attr(LOGO_IMAGE, ALT) },
            { tags.firstText(TITLE, ::publisherFromTitle) },
        ) { guess -> textCleaner.publisher(guess)?.takeIf { namesSite(it, page.url) } }
    }

    /**
     * Whether [name] holds the name [url]'s registered domain is under: "The Verge" for theverge.com,
     * "BBC News" for www.bbc.co.uk. A short name like the "x" of x.com must be the whole name.
     * Hosts without a registered domain, such as IP addresses, can't be checked and keep any name.
     */
    private fun namesSite(name: String, url: HttpUrl): Boolean {
        val siteName = url.topPrivateDomain()?.substringBefore('.')?.lettersAndDigits() ?: return true
        val letters = name.lettersAndDigits()
        if (siteName.length < MIN_NAME_TO_CONTAIN) {
            return letters == siteName
        }

        return siteName in letters
    }

    private fun String.lettersAndDigits(): String = lowercase().filter(Char::isLetterOrDigit)

    /** The part of [title] after its last "-" or "|" separator. */
    private fun publisherFromTitle(title: String): String? {
        var result = TITLE_SEPARATOR.find(title)?.groupValues?.get(1) ?: return null
        while (true) {
            result = TITLE_SEPARATOR.find(result)?.groupValues?.get(1) ?: return result
        }
    }

    private companion object {
        const val LOGO_ID = "#logo"
        const val LOGO_CLASS = ".logo"
        const val BRAND_LINK = "a[class*=brand]"
        const val LOGO_LINK_IMAGE = "[class*=logo] a img[alt]"
        const val LOGO_IMAGE = "[class*=logo] img[alt]"
        const val TITLE = "title"
        const val ALT = "alt"
        const val MIN_NAME_TO_CONTAIN = 3

        val TITLE_SEPARATOR = Regex("^.*?[-|][${Whitespace.CLASS_BODY}]+(.*)\\z")
    }
}
