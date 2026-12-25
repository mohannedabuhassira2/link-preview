package com.mohannedabuhassira.linkpreview.fields.text

import com.mohannedabuhassira.linkpreview.clean.text.TextCleaner
import com.mohannedabuhassira.linkpreview.fields.firstOf
import com.mohannedabuhassira.linkpreview.page.JsonLdPaths
import com.mohannedabuhassira.linkpreview.page.MetaTags
import com.mohannedabuhassira.linkpreview.page.Page

/** The page's title, from the first place that has one. */
internal class TitleRules(
    private val textCleaner: TextCleaner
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
