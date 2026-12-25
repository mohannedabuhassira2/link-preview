package com.mohannedabuhassira.linkpreview.sites

import com.mohannedabuhassira.linkpreview.page.Page
import okhttp3.HttpUrl

/**
 * Rules for one site, e.g. X or YouTube. Each field's rule runs before the rules for every page and
 * wins when it returns a value; null hands the field to them.
 */
internal interface SiteRules {
    /** Whether these rules handle the page at [url]. */
    fun test(url: HttpUrl): Boolean

    fun url(page: Page): String? = null
    fun title(page: Page): String? = null
    fun description(page: Page): String? = null
    suspend fun imageUrl(page: Page): String? = null
    fun author(page: Page): String? = null
    fun siteName(page: Page): String? = null
    fun date(page: Page): String? = null
    fun logoUrl(page: Page): String? = null

    /** Whether the page's language tags describe its content. When not, the page gets no language. */
    val readsLanguage: Boolean get() = true
}

/** Whether [url]'s host is one of [domains] or a subdomain of one. */
internal fun isUrlOnDomains(url: HttpUrl, domains: List<String>): Boolean {
    val host = url.host.lowercase()
    return domains.any { host == it || host.endsWith(".$it") }
}
