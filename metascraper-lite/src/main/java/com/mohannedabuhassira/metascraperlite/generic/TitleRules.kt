package com.mohannedabuhassira.metascraperlite.generic

import com.mohannedabuhassira.metascraperlite.html.JsonLdPaths
import com.mohannedabuhassira.metascraperlite.html.MetaTags
import com.mohannedabuhassira.metascraperlite.rules.Page
import com.mohannedabuhassira.metascraperlite.text.TextCleaner

/** metascraper-title (metascraper-title/src/index.js). */
internal class TitleRules(
    private val textCleaner: TextCleaner,
) {
    fun title(page: Page): String? {
        val tags = page.tags
        return firstOf(
            { tags.meta(MetaTags.OG_TITLE) },
            { tags.meta(MetaTags.TWITTER_TITLE) },
            { tags.documentTitle },
            { tags.jsonLd(JsonLdPaths.HEADLINE) },
            { tags.firstText(POST_TITLE) },
            { tags.firstText(ENTRY_TITLE) },
            { tags.firstText(H1_TITLE_LINK) },
            { tags.firstText(H1_TITLE) },
        ) { textCleaner.title(it) }
    }

    private companion object {
        const val POST_TITLE = ".post-title"
        const val ENTRY_TITLE = ".entry-title"
        const val H1_TITLE_LINK = "h1[class*=title] a"
        const val H1_TITLE = "h1[class*=title]"
    }
}
