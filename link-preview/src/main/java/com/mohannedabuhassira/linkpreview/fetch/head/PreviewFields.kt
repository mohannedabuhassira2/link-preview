package com.mohannedabuhassira.linkpreview.fetch.head

import com.mohannedabuhassira.linkpreview.page.MetaTags
import org.jsoup.nodes.Document

/** How many of a title, a description and an image the page has: what a link preview shows. */
internal fun Document.previewFields(): Int =
    listOf(
        title().isNotBlank() || hasContent(TITLE_TAGS),
        hasContent(DESCRIPTION_TAGS),
        hasContent(IMAGE_TAGS),
    ).count { it }

/** Whether the page has a title, a description and an image. */
internal fun Document.isComplete(): Boolean = previewFields() == PREVIEW_FIELDS

private fun Document.hasContent(tags: List<String>): Boolean =
    tags.any { tag ->
        select("meta[name=$tag], meta[property=$tag]")
            .any { it.attr("content").isNotBlank() }
    }

private const val PREVIEW_FIELDS = 3

private val TITLE_TAGS = listOf(MetaTags.OG_TITLE, MetaTags.TWITTER_TITLE)

private val DESCRIPTION_TAGS = listOf(MetaTags.OG_DESCRIPTION, MetaTags.TWITTER_DESCRIPTION, MetaTags.DESCRIPTION)

private val IMAGE_TAGS = listOf(
    MetaTags.OG_IMAGE,
    MetaTags.OG_IMAGE_URL,
    MetaTags.OG_IMAGE_SECURE_URL,
    MetaTags.TWITTER_IMAGE,
    MetaTags.TWITTER_IMAGE_SRC,
)
