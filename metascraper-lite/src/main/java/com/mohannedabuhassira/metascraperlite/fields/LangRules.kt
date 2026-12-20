package com.mohannedabuhassira.metascraperlite.fields

import com.mohannedabuhassira.metascraperlite.clean.TextCleaner
import com.mohannedabuhassira.metascraperlite.page.MetaTags
import com.mohannedabuhassira.metascraperlite.page.Page

/** The page's language, from the first place that has one. */
internal class LangRules(
    private val textCleaner: TextCleaner,
) {
    fun lang(page: Page): String? {
        val tags = page.tags
        return firstOf(
            { tags.meta(MetaTags.OG_LOCALE) },
            { tags.attr(ITEMPROP_IN_LANGUAGE, CONTENT) },
            { tags.attr(HTML, LANG) },
        ) { textCleaner.lang(it) }
    }

    private companion object {
        const val ITEMPROP_IN_LANGUAGE = "meta[itemprop=inLanguage]"
        const val CONTENT = "content"
        const val HTML = "html"
        const val LANG = "lang"
    }
}
