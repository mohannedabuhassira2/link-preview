package com.mohannedabuhassira.metascraperlite.generic

import com.mohannedabuhassira.metascraperlite.html.MetaTags
import com.mohannedabuhassira.metascraperlite.rules.Page
import com.mohannedabuhassira.metascraperlite.text.TextCleaner

/** metascraper-lang (metascraper-lang/src/index.js). */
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
