package com.mohannedabuhassira.linkpreview.fields.text

import com.mohannedabuhassira.linkpreview.clean.text.TextCleaner
import com.mohannedabuhassira.linkpreview.fields.firstOf
import com.mohannedabuhassira.linkpreview.page.JsonLdPaths
import com.mohannedabuhassira.linkpreview.page.MetaTags
import com.mohannedabuhassira.linkpreview.page.Page

/** The page's author, from the first place that has one. */
internal class AuthorRules(
    private val textCleaner: TextCleaner
) {
    fun author(page: Page): String? {
        val tags = page.tags
        return firstOf(
            { tags.jsonLd(JsonLdPaths.AUTHOR_NAME) },
            { tags.jsonLd(JsonLdPaths.BRAND_NAME) },
            { tags.meta(MetaTags.AUTHOR) },
            { tags.meta(MetaTags.ARTICLE_AUTHOR) },
            { tags.meta(MetaTags.TWITTER_CREATOR) },
        ) {
            textCleaner.author(it)
        }
    }
}
