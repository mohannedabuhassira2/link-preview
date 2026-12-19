package com.mohannedabuhassira.metascraperlite.generic

import com.mohannedabuhassira.metascraperlite.html.JsonLdPaths
import com.mohannedabuhassira.metascraperlite.html.MetaTags
import com.mohannedabuhassira.metascraperlite.rules.Page
import com.mohannedabuhassira.metascraperlite.text.TextCleaner
import com.mohannedabuhassira.metascraperlite.text.Whitespace

/** metascraper-publisher (metascraper-publisher/src/index.js). */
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
            { tags.firstText(LOGO_ID) },
            { tags.firstText(LOGO_CLASS) },
            { tags.firstText(BRAND_LINK) },
            { tags.attr(LOGO_LINK_IMAGE, ALT) },
            { tags.attr(LOGO_IMAGE, ALT) },
            { tags.firstText(TITLE, ::publisherFromTitle) },
        ) { textCleaner.publisher(it) }
    }

    /** metascraper-publisher `getFromTitle`. */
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

        /** metascraper-publisher `REGEX_TITLE`: `/^.*?[-|]\s+(.*)$/`. */
        val TITLE_SEPARATOR = Regex("^.*?[-|][${Whitespace.CLASS_BODY}]+(.*)\\z")
    }
}
