package com.mohannedabuhassira.linkpreview.fields.text

import com.mohannedabuhassira.linkpreview.clean.text.TextCleaner
import com.mohannedabuhassira.linkpreview.fields.firstOf
import com.mohannedabuhassira.linkpreview.page.MetaTags
import com.mohannedabuhassira.linkpreview.page.Page

/** The page's language, from the first place that has one. */
internal class LanguageRules(
    private val textCleaner: TextCleaner
) {
    fun language(page: Page): String? {
        val tags = page.tags
        return firstOf(
            { tags.meta(MetaTags.OG_LOCALE) },
            { tags.attr(ITEMPROP_IN_LANGUAGE, CONTENT) },
            { tags.attr(HTML, LANG) },
        ) {
            textCleaner.language(it)
        }
    }

    private companion object {
        const val ITEMPROP_IN_LANGUAGE = "meta[itemprop=inLanguage]"
        const val CONTENT = "content"
        const val HTML = "html"
        const val LANG = "lang"
    }
}
