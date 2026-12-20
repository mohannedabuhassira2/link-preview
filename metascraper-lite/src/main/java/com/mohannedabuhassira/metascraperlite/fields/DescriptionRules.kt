package com.mohannedabuhassira.metascraperlite.fields

import com.mohannedabuhassira.metascraperlite.clean.TextCleaner
import com.mohannedabuhassira.metascraperlite.page.ItemProps
import com.mohannedabuhassira.metascraperlite.page.JsonLdPaths
import com.mohannedabuhassira.metascraperlite.page.MetaTags
import com.mohannedabuhassira.metascraperlite.page.Page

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
