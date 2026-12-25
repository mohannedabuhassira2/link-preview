package com.mohannedabuhassira.linkpreview.fields.text

import com.mohannedabuhassira.linkpreview.clean.text.TextCleaner
import com.mohannedabuhassira.linkpreview.fields.firstOf
import com.mohannedabuhassira.linkpreview.page.ItemProps
import com.mohannedabuhassira.linkpreview.page.JsonLdPaths
import com.mohannedabuhassira.linkpreview.page.MetaTags
import com.mohannedabuhassira.linkpreview.page.Page

/** The page's description, from the first place that has one. */
internal class DescriptionRules(
    private val textCleaner: TextCleaner
) {
    fun description(page: Page): String? {
        val tags = page.tags
        return firstOf(
            { tags.meta(MetaTags.OG_DESCRIPTION) },
            { tags.meta(MetaTags.TWITTER_DESCRIPTION) },
            { tags.meta(MetaTags.DESCRIPTION) },
            { tags.itemProp(ItemProps.DESCRIPTION) },
            { tags.jsonLd(JsonLdPaths.ARTICLE_BODY) },
            { tags.jsonLd(JsonLdPaths.DESCRIPTION) },
        ) {
            textCleaner.description(it)
        }
    }
}
