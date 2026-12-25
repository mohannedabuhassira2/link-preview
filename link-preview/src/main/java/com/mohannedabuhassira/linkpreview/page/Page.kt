package com.mohannedabuhassira.linkpreview.page

import okhttp3.HttpUrl

/** What every rule reads: the page's URL and its <head>. */
internal class Page(
    /** The page's URL after redirects, or [requestedUrl] when there's no page. */
    val url: HttpUrl,
    /** The URL as given, before redirects, e.g. a youtu.be or t.co short link. */
    val requestedUrl: HttpUrl,
    /** The page's <head>, to look tags up in. */
    val tags: HtmlTags
) {
    /** Both URLs, the given one first, for rules that read IDs or usernames from the path. */
    val urls: List<HttpUrl> get() = listOf(requestedUrl, url).distinct()
}
