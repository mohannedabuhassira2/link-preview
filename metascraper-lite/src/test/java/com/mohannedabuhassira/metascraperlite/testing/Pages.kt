package com.mohannedabuhassira.metascraperlite.testing

import com.mohannedabuhassira.metascraperlite.page.HtmlTags
import com.mohannedabuhassira.metascraperlite.page.Page
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.jsoup.Jsoup
import org.jsoup.nodes.Document

internal const val PAGE_URL = "https://example.com/post"

/** The page at [url] whose `<head>` [head] writes, as the rules read it. */
internal fun page(url: String = PAGE_URL, lang: String? = null, head: HeadBuilder.() -> Unit = {}): Page {
    val pageUrl = url.toHttpUrl()
    return Page(url = pageUrl, requestedUrl = pageUrl, tags = HtmlTags.from(document(url, lang, head)))
}

private fun document(url: String, lang: String? = null, head: HeadBuilder.() -> Unit): Document =
    Jsoup.parse(HeadBuilder().apply(head).html(lang), url)

/** Writes a `<head>`: `title("…")`, `property("og:title", "…")`, `jsonLd("""{…}""")` and so on. */
internal class HeadBuilder {
    private val tags = StringBuilder()

    fun title(text: String) = add("<title>${text.escaped()}</title>")

    fun meta(name: String, content: String) = add("""<meta name="$name" content="${content.escaped()}">""")

    fun property(property: String, content: String) =
        add("""<meta property="$property" content="${content.escaped()}">""")

    fun itemProp(name: String, content: String) = add("""<meta itemprop="$name" content="${content.escaped()}">""")

    fun link(rel: String, href: String, sizes: String? = null) {
        val sizesAttribute = sizes?.let { """ sizes="$it"""" }.orEmpty()
        add("""<link rel="$rel" href="$href"$sizesAttribute>""")
    }

    fun jsonLd(json: String) = add("""<script type="application/ld+json">$json</script>""")

    /** Markup as it is, for anything the other functions don't write. */
    fun raw(markup: String) = add(markup)

    fun html(lang: String?): String {
        val langAttribute = lang?.let { """ lang="$it"""" }.orEmpty()
        return "<html$langAttribute><head>$tags</head><body></body></html>"
    }

    private fun add(markup: String) {
        tags.append(markup).append('\n')
    }

    private fun String.escaped(): String =
        replace("&", "&amp;")
            .replace("\"", "&quot;")
            .replace("<", "&lt;")
}
