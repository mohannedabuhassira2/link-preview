package com.mohannedabuhassira.linkpreview

/**
 * What [LinkPreview] reads from a page. Every value is cleaned, or null when the page has
 * none.
 */
public data class Metadata(
    /**
     * The page's own URL (og:url, canonical link and so on), else the URL after redirects, or
     * the URL as given when the page couldn't be fetched.
     */
    public val url: String,
    /** The page's title, e.g. its og:title or `<title>`. */
    public val title: String? = null,
    /** A short summary of the page, e.g. its og:description. */
    public val description: String? = null,
    /** An absolute image URL. */
    public val imageUrl: String? = null,
    /** The site's name, e.g. "The Verge" or "YouTube". */
    public val siteName: String? = null,
    /** Who wrote or posted it, e.g. "Jane Doe"; several authors are joined, as in "Jane Doe and John Roe". */
    public val author: String? = null,
    /**
     * When the page was last updated, else when it was published, as an ISO 8601 date, e.g.
     * "2026-12-08T00:00:00.000Z".
     */
    public val date: String? = null,
    /** An absolute URL of the site's logo. */
    public val logoUrl: String? = null,
    /** An ISO 639-1 language code, e.g. "en". */
    public val language: String? = null,
)
