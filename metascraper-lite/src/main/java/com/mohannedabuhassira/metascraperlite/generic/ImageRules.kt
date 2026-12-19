package com.mohannedabuhassira.metascraperlite.generic

import com.mohannedabuhassira.metascraperlite.html.ItemProps
import com.mohannedabuhassira.metascraperlite.html.JsonLdPaths
import com.mohannedabuhassira.metascraperlite.html.MetaTags
import com.mohannedabuhassira.metascraperlite.rules.Page

/**
 * metascraper-image (metascraper-image/src/index.js).
 *
 * Not ported: the four `<img>` steps (`article img[src]`, `#content img[src]`, author images and
 * visible images), with their candidate budget, visibility and placeholder checks. A <head> has
 * no `<img>` for them to find.
 */
internal class ImageRules {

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
        ) { tags.toDeclaredImageUrl(it) }
    }
}
