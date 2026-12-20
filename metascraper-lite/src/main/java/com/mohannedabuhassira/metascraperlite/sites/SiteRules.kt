package com.mohannedabuhassira.metascraperlite.sites

import com.mohannedabuhassira.metascraperlite.page.Page
import okhttp3.HttpUrl

/**
 * A metascraper site package, e.g. metascraper-x. Each field's rule runs before the generic
 * rules and wins when it returns a value; null hands the field to the generic rules.
 */
internal interface SiteRules {
    /** metascraper `rules.test`: whether this package handles the page at [url]. */
    fun test(url: HttpUrl): Boolean

    fun url(page: Page): String? = null
    fun title(page: Page): String? = null
    fun description(page: Page): String? = null
    suspend fun image(page: Page): String? = null
    fun author(page: Page): String? = null
    fun publisher(page: Page): String? = null
    fun date(page: Page): String? = null
    fun logo(page: Page): String? = null
}

/** metascraper-helpers `isUrlOnDomains`: [url]'s host is one of [domains] or a subdomain of one. */
internal fun isUrlOnDomains(url: HttpUrl, domains: List<String>): Boolean {
    val host = url.host.lowercase()
    return domains.any { host == it || host.endsWith(".$it") }
}
