package com.mohannedabuhassira.metascraperlite

/**
 * What [MetascraperLite] reads from a page. Every value is cleaned, or null when the page has
 * none.
 */
public data class Metadata(
    /**
     * The page's own URL (og:url, canonical link and so on), else the URL after redirects, or
     * the URL as given when the page couldn't be fetched.
     */
    public val url: String,
    public val title: String? = null,
    public val description: String? = null,
    /** An absolute image URL. */
    public val image: String? = null,
    /** The site's name, e.g. "The Verge" or "YouTube". */
    public val publisher: String? = null,
    public val author: String? = null,
    /** An ISO 8601 date, e.g. "2026-12-08T00:00:00.000Z". */
    public val date: String? = null,
    /** An absolute URL of the site's logo. */
    public val logo: String? = null,
    /** An ISO 639-1 language code, e.g. "en". */
    public val lang: String? = null,
)
