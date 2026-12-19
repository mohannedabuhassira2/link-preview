package com.mohannedabuhassira.metascraperlite.generic

import com.mohannedabuhassira.metascraperlite.html.ItemProps
import com.mohannedabuhassira.metascraperlite.html.JsonLdPaths
import com.mohannedabuhassira.metascraperlite.html.MetaTags
import com.mohannedabuhassira.metascraperlite.rules.Page
import com.mohannedabuhassira.metascraperlite.text.TextCleaner

/** metascraper-description (metascraper-description/src/index.js). */
internal class DescriptionRules(
    private val textCleaner: TextCleaner,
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
        ) { textCleaner.description(it) }
    }
}
