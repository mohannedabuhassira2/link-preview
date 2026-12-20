package com.mohannedabuhassira.metascraperlite.page

import com.mohannedabuhassira.metascraperlite.clean.condenseWhitespace
import com.mohannedabuhassira.metascraperlite.clean.toDeclaredImageUrl
import com.mohannedabuhassira.metascraperlite.clean.toImageUrl
import com.mohannedabuhassira.metascraperlite.clean.toUrl
import kotlinx.serialization.json.JsonObject
import okhttp3.HttpUrl
import org.jsoup.nodes.Document

/**
 * A page's <head>, read the way metascraper's helpers read the DOM. Tags are looked up with the
 * names in [MetaTags], [ItemProps] and [JsonLdPaths], so rules never spell a tag out themselves.
 */
internal class HtmlTags private constructor(
    private val document: Document,
    private val pageUrl: HttpUrl,
    /** Every `<meta>` with a name, property or itemprop, in page order. */
    private val metaElements: List<MetaElement>,
    /** The text of each `<script type="application/ld+json">`. */
    private val jsonLdScripts: List<String>,
    /** metascraper `$filter($, $('title'))`: the first <title> with text. */
    val documentTitle: String?
) {
    private val jsonLd: JsonLd by lazy { JsonLd.parse(jsonLdScripts) }

    /**
     * metascraper `$meta`: content of the first `<meta>` whose name or property is [tag] (one of
     * [MetaTags]), ignoring case. Null when that tag's content is blank.
     */
    fun meta(tag: String): String? {
        val key = tag.lowercase()
        return metaElements.firstOrNull { it.name == key || it.property == key }?.content
    }

    /** metascraper `$('meta[itemprop="…"]').attr('content')`, for one of [ItemProps]. */
    fun itemProp(name: String): String? = metaElements.firstOrNull { it.itemProp == name }?.content

    /**
     * metascraper `$('meta[name*="…" i]').attr('content')`: content of the first `<meta>` whose
     * name (or property) contains the given text, ignoring case.
     */
    fun metaContaining(name: String? = null, property: String? = null): String? =
        metaElements.firstOrNull { element ->
            name != null && name in element.name || property != null && property in element.property
        }?.content

    /**
     * metascraper `$('link[rel="…"][sizes="…"]').attr('href')`: href of the first `<link>` with
     * that rel (one of [LinkRels]) and, when given, sizes.
     */
    fun link(rel: String, sizes: String? = null): String? {
        val sizesSelector = sizes?.let { "[sizes=\"$it\"]" }.orEmpty()
        return document.selectFirst("link[rel=\"$rel\"]$sizesSelector")
            ?.attr("href")
            ?.ifBlank { null }
    }

    /** metascraper `$('script[id="…"]').text()`: the text of the `<script>` with that id. */
    fun script(id: String): String? =
        document.selectFirst("script[id=\"$id\"]")
            ?.data()
            ?.ifEmpty { null }

    /** metascraper-helpers `getHtml($)`: the markup of the page, which here ends with its <head>. */
    val html: String by lazy { document.outerHtml() }

    /** metascraper `$jsonld(path)`, for one of [JsonLdPaths]. */
    fun jsonLd(path: String): String? = jsonLd.value(path)

    /** metascraper `$jsonld(path)` when its value is an object. */
    fun jsonLdObject(path: String): JsonObject? = jsonLd.objectAt(path)

    /**
     * metascraper `$(selector).attr(attribute)`: the attribute of the first element [selector]
     * matches.
     *
     * Differs: jsoup matches attribute values ignoring case, as metascraper's selectors do only
     * where they end in " i".
     */
    fun attr(selector: String, attribute: String): String? =
        document.selectFirst(selector)
            ?.attr(attribute)
            ?.ifEmpty { null }

    /** metascraper `$(selector).get().map(el => $(el).attr(attribute))`, skipping empty ones. */
    fun attrs(selector: String, attribute: String): List<String> =
        document.select(selector)
            .map { it.attr(attribute) }
            .filter(String::isNotEmpty)

    /**
     * metascraper `$filter($, $(selector), fn)`: the first value [transform] gives for the
     * condensed text of the elements [selector] matches, skipping empty ones.
     */
    fun firstText(selector: String, transform: (String) -> String? = { it }): String? =
        document.select(selector)
            .firstNotNullOfOrNull { element ->
                transform(condenseWhitespace(element.text()))?.ifEmpty { null }
            }

    /** metascraper-helpers `url()`. */
    fun toUrl(value: String?): String? = toUrl(value, pageUrl)

    /** metascraper-helpers `image()`, for an image a site rule picks. */
    fun toImageUrl(value: String?): String? = toImageUrl(value, pageUrl)

    /** metascraper-image `isDeclaredImage`, for an image tag. */
    fun toDeclaredImageUrl(value: String?): String? = toDeclaredImageUrl(value, pageUrl)

    private class MetaElement(
        val name: String,
        val property: String,
        val itemProp: String,
        val content: String?
    )

    companion object {
        /** Reads [document] as the page at [pageUrl], which relative URLs resolve against. */
        fun from(document: Document, pageUrl: HttpUrl): HtmlTags {
            val metaElements = document.select("meta")
                .map { element ->
                    MetaElement(
                        name = element.attr("name").lowercase(),
                        property = element.attr("property").lowercase(),
                        itemProp = element.attr("itemprop"),
                        content = element.attr("content").ifBlank { null }
                    )
                }
                .filter { it.name.isNotEmpty() || it.property.isNotEmpty() || it.itemProp.isNotEmpty() }
            val documentTitle = document.select("title")
                .firstNotNullOfOrNull { it.text().ifBlank { null } }
            val jsonLdScripts = document.select("script[type=application/ld+json]").map { it.data() }

            return HtmlTags(document, pageUrl, metaElements, jsonLdScripts, documentTitle)
        }
    }
}

/** `<link rel>` values the rules read. */
internal object LinkRels {
    const val APPLE_TOUCH_ICON = "apple-touch-icon"
    const val CANONICAL = "canonical"
}

/** `<meta>` names and properties the rules read. */
internal object MetaTags {
    const val OG_TITLE = "og:title"
    const val OG_DESCRIPTION = "og:description"
    const val OG_IMAGE = "og:image"
    const val OG_IMAGE_SECURE_URL = "og:image:secure_url"
    const val OG_IMAGE_URL = "og:image:url"
    const val OG_SITE_NAME = "og:site_name"
    const val OG_URL = "og:url"
    const val OG_LOGO = "og:logo"
    const val OG_LOCALE = "og:locale"
    const val TWITTER_URL = "twitter:url"
    const val TWITTER_CREATOR = "twitter:creator"
    const val DATE = "date"
    const val AUTHOR = "author"
    const val ARTICLE_AUTHOR = "article:author"
    const val TWITTER_TITLE = "twitter:title"
    const val TWITTER_DESCRIPTION = "twitter:description"
    const val TWITTER_IMAGE = "twitter:image"
    const val TWITTER_IMAGE_SRC = "twitter:image:src"
    const val TWITTER_APP_NAME_IPHONE = "twitter:app:name:iphone"
    const val TWITTER_APP_NAME_IPAD = "twitter:app:name:ipad"
    const val TWITTER_APP_NAME_GOOGLE_PLAY = "twitter:app:name:googleplay"
    const val DESCRIPTION = "description"
    const val PUBLISHER = "publisher"
    const val APPLICATION_NAME = "application-name"
    const val APP_TITLE = "app-title"
    const val APP_NAME = "app_name"
}

/** `<meta itemprop>` names the rules read. */
internal object ItemProps {
    const val DESCRIPTION = "description"
    const val IMAGE = "image"
}

/** JSON-LD paths the rules read, in metascraper's `$jsonld` notation. */
internal object JsonLdPaths {
    const val HEADLINE = "headline"
    const val ARTICLE_BODY = "articleBody"
    const val DESCRIPTION = "description"
    const val FIRST_IMAGE_URL = "image.0.url"
    const val IMAGE_URL = "image.url"
    const val IMAGE = "image"
    const val PUBLISHER_NAME = "publisher.name"
    const val AUTHOR_NAME = "author.name"
    const val BRAND_NAME = "brand.name"
    const val DATE_MODIFIED = "dateModified"
    const val DATE_PUBLISHED = "datePublished"
    const val DATE_CREATED = "dateCreated"
    const val BRAND_LOGO = "brand.logo"
    const val ORGANIZATION_LOGO = "organization.logo"
    const val PLACE_LOGO = "place.logo"
    const val PRODUCT_LOGO = "product.logo"
    const val SERVICE_LOGO = "service.logo"
    const val PUBLISHER_LOGO = "publisher.logo"
    const val LOGO_URL = "logo.url"
    const val LOGO = "logo"
    const val MAIN_ENTITY_DESCRIPTION = "mainEntity.description"
    const val MAIN_ENTITY_IMAGE = "mainEntity.image.contentUrl"
}
