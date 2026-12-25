package com.mohannedabuhassira.linkpreview.page

import com.mohannedabuhassira.linkpreview.clean.text.condenseWhitespace
import kotlinx.serialization.json.JsonObject
import org.jsoup.nodes.Document

/**
 * A page's `<head>`, with a lookup for each kind of tag the rules read:
 *
 * - `<meta>` tags, like `<meta property="og:title" content="Big story">`,
 * - `<link>` tags, like the favicon's `<link rel="icon" href="/favicon.png">`,
 * - the JSON-LD in `<script type="application/ld+json">`, through [JsonLd],
 * - any other element, by CSS selector.
 *
 * Tags are named in [MetaTags], [ItemProps], [LinkRels] and [JsonLdPaths], so rules never spell a tag
 * out themselves.
 */
internal class HtmlTags private constructor(
    private val document: Document,
    /** Every `<meta>` with a name, property or itemprop, in page order. */
    private val metaElements: List<MetaElement>,
    /** The text of each `<script type="application/ld+json">`. */
    private val jsonLdScripts: List<String>,
    /** The first `<title>` with text. */
    val documentTitle: String?
) {
    private val jsonLd: JsonLd by lazy { JsonLd.parse(jsonLdScripts) }

    // <meta> tags

    /** Content of the first `<meta>` whose name or property is [tag], ignoring case. */
    fun meta(tag: String): String? {
        val key = tag.lowercase()
        return metaElements.firstOrNull { it.name == key || it.property == key }?.content
    }

    /** Content of the first `<meta>` whose name or property contains the given text, ignoring case. */
    fun metaContaining(name: String? = null, property: String? = null): String? =
        metaElements.firstOrNull { element ->
            name != null && name in element.name || property != null && property in element.property
        }?.content

    /** Content of the first `<meta>` with this itemprop. */
    fun itemProp(name: String): String? = metaElements.firstOrNull { it.itemProp == name }?.content

    // <link> tags

    /** Href of the first `<link>` with that rel and, when given, sizes. */
    fun link(rel: String, sizes: String? = null): String? {
        val sizesSelector = sizes?.let { "[sizes=\"$it\"]" }.orEmpty()
        return document.selectFirst("link[rel=\"$rel\"]$sizesSelector")
            ?.attr("href")
            ?.ifBlank { null }
    }

    /** Href of the `<link>` with that rel whose sizes, like "192x192", are the biggest, else the first. */
    fun biggestLink(rel: String): String? =
        document.select("link[rel=\"$rel\"][href]")
            .maxByOrNull { it.attr("sizes").substringBefore('x').toIntOrNull() ?: 0 }
            ?.attr("href")
            ?.ifBlank { null }

    // JSON-LD

    /** The JSON-LD text at [path], like "publisher.name". */
    fun jsonLd(path: String): String? = jsonLd.text(path)

    /** The JSON-LD object at [path], like a `{ url, width, height }` logo. */
    fun jsonLdObject(path: String): JsonObject? = jsonLd.objectAt(path)

    // Any element

    /** The attribute of the first element [selector] matches. jsoup ignores case in attribute values. */
    fun attr(selector: String, attribute: String): String? =
        document.selectFirst(selector)
            ?.attr(attribute)
            ?.ifEmpty { null }

    /** The attribute of each element [selector] matches, skipping empty ones. */
    fun attrs(selector: String, attribute: String): List<String> =
        document.select(selector)
            .map { it.attr(attribute) }
            .filter(String::isNotEmpty)

    /**
     * The first value [transform] gives for the text of the elements [selector] matches, with its
     * whitespace collapsed, skipping empty ones.
     */
    fun firstText(selector: String, transform: (String) -> String? = { it }): String? =
        document.select(selector)
            .firstNotNullOfOrNull { element ->
                transform(condenseWhitespace(element.text()))?.ifEmpty { null }
            }

    private class MetaElement(
        val name: String,
        val property: String,
        val itemProp: String,
        val content: String?
    )

    companion object {
        fun from(document: Document): HtmlTags {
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

            return HtmlTags(document, metaElements, jsonLdScripts, documentTitle)
        }
    }
}
