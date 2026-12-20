package com.mohannedabuhassira.metascraperlite.fields

import com.mohannedabuhassira.metascraperlite.clean.ImageUrlCleaner
import com.mohannedabuhassira.metascraperlite.page.ItemProps
import com.mohannedabuhassira.metascraperlite.page.JsonLdPaths
import com.mohannedabuhassira.metascraperlite.page.MetaTags
import com.mohannedabuhassira.metascraperlite.page.Page

/** The page's preview image, from the first place that has one. */
internal class ImageRules(
    private val imageUrlCleaner: ImageUrlCleaner
) {

    fun image(page: Page): String? {
        val tags = page.tags
        return firstOf(
            { tags.meta(MetaTags.OG_IMAGE_SECURE_URL) },
            { tags.meta(MetaTags.OG_IMAGE_URL) },
            { tags.meta(MetaTags.OG_IMAGE) },
            { tags.meta(MetaTags.TWITTER_IMAGE_SRC) },
            { tags.meta(MetaTags.TWITTER_IMAGE) },
            { tags.itemProp(ItemProps.IMAGE) },
            { tags.jsonLd(JsonLdPaths.FIRST_IMAGE_URL) },
            { tags.jsonLd(JsonLdPaths.IMAGE_URL) },
            { tags.jsonLd(JsonLdPaths.IMAGE) },
        ) { imageUrlCleaner.clean(it, page.url) }
    }
}
