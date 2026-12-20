package com.mohannedabuhassira.metascraperlite.fields

import com.mohannedabuhassira.metascraperlite.clean.DateCleaner
import com.mohannedabuhassira.metascraperlite.clean.TextCleaner
import com.mohannedabuhassira.metascraperlite.clean.Whitespace
import com.mohannedabuhassira.metascraperlite.page.JsonLdPaths
import com.mohannedabuhassira.metascraperlite.page.MetaTags
import com.mohannedabuhassira.metascraperlite.page.Page

/** metascraper-author (metascraper-author/src/index.js). */
internal class AuthorRules(
    private val textCleaner: TextCleaner,
    private val dateCleaner: DateCleaner,
) {
    fun author(page: Page): String? {
        val tags = page.tags
        val steps: List<() -> String?> = listOf(
            { author(tags.jsonLd(JsonLdPaths.AUTHOR_NAME)) },
            { author(tags.jsonLd(JsonLdPaths.BRAND_NAME)) },
            { author(tags.meta(MetaTags.AUTHOR)) },
            { author(tags.meta(MetaTags.ARTICLE_AUTHOR)) },
            { author(tags.firstText(ITEMPROP_AUTHOR_NAME)) },
            { author(tags.firstText(ITEMPROP_AUTHOR)) },
            { author(tags.firstText(REL_AUTHOR)) },
            { strict(author(tags.firstText(AUTHOR_CLASS_LINK))) },
            { strict(author(tags.firstText(LINK_IN_AUTHOR_CLASS))) },
            { strict(author(tags.firstText(AUTHOR_PAGE_LINK))) },
            { author(tags.firstText(SCREENNAME_LINK)) },
            { strict(author(tags.firstText(AUTHOR_CLASS))) },
            { strict(author(tags.firstText(BYLINE_CLASS, ::bylineWithoutDate))) },
            { author(tags.meta(MetaTags.TWITTER_CREATOR)) },
        )

        return steps.firstNotNullOfOrNull { it() }
    }

    private fun author(value: String?): String? = value?.let(textCleaner::author)

    /** metascraper-author `strict`: at least two words. */
    private fun strict(value: String?): String? = value?.takeIf(STRICT::containsMatchIn)

    private fun bylineWithoutDate(text: String): String? = text.takeIf { dateCleaner.date(it) == null }

    private companion object {
        const val ITEMPROP_AUTHOR_NAME = "[itemprop*=author] [itemprop=name]"
        const val ITEMPROP_AUTHOR = "[itemprop*=author]"
        const val REL_AUTHOR = "[rel=author]"
        const val AUTHOR_CLASS_LINK = "a[class*=author]"
        const val LINK_IN_AUTHOR_CLASS = "[class*=author] a"
        const val AUTHOR_PAGE_LINK = "a[href*=\"/author/\"]"
        const val SCREENNAME_LINK = "a[class*=screenname]"
        const val AUTHOR_CLASS = "[class*=author]"
        const val BYLINE_CLASS = "[class*=byline]"

        /** metascraper-author `REGEX_STRICT`: `/^\S+\s+\S+/`. */
        val STRICT = Regex("^[^${Whitespace.CLASS_BODY}]+[${Whitespace.CLASS_BODY}]+[^${Whitespace.CLASS_BODY}]+")
    }
}
