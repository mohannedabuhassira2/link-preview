package com.mohannedabuhassira.linkpreview.sites

import com.mohannedabuhassira.linkpreview.clean.text.TextCleaner
import com.mohannedabuhassira.linkpreview.page.JsonLdPaths
import com.mohannedabuhassira.linkpreview.page.MetaTags
import com.mohannedabuhassira.linkpreview.page.Page
import okhttp3.HttpUrl
import org.jsoup.parser.Parser

/**
 * Rules for Spotify links. The JSON-LD name is the title without the "Listen to … | Spotify" some
 * og:titles have. Who made it is the JSON-LD publisher, which only podcasts have; otherwise it's read
 * by the kind of page, from its URL:
 *
 * - A track, album or episode: og:description starts with it, e.g.
 *   "Rick Astley · Whenever You Need Somebody · Song · 1987".
 * - A show: the JSON-LD author.
 * - A playlist: its <title>, "Hospital Playlist OST - playlist by thisistpaul | Spotify".
 * - An artist: the artist.
 */
internal class SpotifyRules(
    private val textCleaner: TextCleaner
) : SiteRules {
    override fun test(url: HttpUrl): Boolean = isUrlOnDomains(url, DOMAINS)

    /** Spotify's page language is the viewer's, not the music's. */
    override val readsLang: Boolean = false

    override fun title(page: Page): String? =
        page.tags.jsonLd(JsonLdPaths.NAME)
            ?.let(textCleaner::title)

    override fun author(page: Page): String? {
        val tags = page.tags
        val author = tags.jsonLd(JsonLdPaths.PUBLISHER) ?: when (kindOf(page)) {
            Kind.TRACK, Kind.ALBUM, Kind.EPISODE -> tags.meta(MetaTags.OG_DESCRIPTION)?.substringBefore(SEPARATOR)
            Kind.SHOW -> tags.jsonLd(JsonLdPaths.AUTHOR_NAME)
            Kind.ARTIST -> tags.jsonLd(JsonLdPaths.NAME)
            Kind.PLAYLIST -> tags.documentTitle?.let { PLAYLIST_TITLE.find(it) }?.groupValues?.get(1)
            null -> null
        }

        return author?.let(textCleaner::author)
    }

    /**
     * og:description, after its "Listen to … on Spotify. " when it has one; otherwise an episode's or
     * show's description after those words. Spotify escapes some descriptions twice, so they're
     * decoded once more.
     */
    override fun description(page: Page): String? {
        val description = page.tags.meta(MetaTags.OG_DESCRIPTION)?.let { afterListenOnSpotify(it) ?: it }
            ?: summary(page)
            ?: return null

        return textCleaner.description(Parser.unescapeEntities(description, false))
    }

    override fun publisher(page: Page): String = "Spotify"

    /** An episode's or show's description after its "Listen to … on Spotify. ". */
    private fun summary(page: Page): String? = when (kindOf(page)) {
        Kind.EPISODE, Kind.SHOW -> page.tags.meta(MetaTags.DESCRIPTION)?.let(::afterListenOnSpotify)
        else -> null
    }

    /** The text after "… on Spotify. ", or null when [text] doesn't have it. */
    private fun afterListenOnSpotify(text: String): String? =
        text.substringAfter(LISTEN_ON_SPOTIFY, missingDelimiterValue = "")
            .ifEmpty { null }

    /** The kind from the URL's first segment, after a locale such as "intl-de". */
    private fun kindOf(page: Page): Kind? {
        val segment = page.url.pathSegments
            .filter(String::isNotEmpty)
            .dropWhile { it.startsWith(LOCALE_PREFIX) }
            .firstOrNull()

        return Kind.entries.firstOrNull { it.segment == segment }
    }

    private enum class Kind(val segment: String) {
        TRACK("track"),
        ALBUM("album"),
        EPISODE("episode"),
        SHOW("show"),
        PLAYLIST("playlist"),
        ARTIST("artist")
    }

    private companion object {
        val DOMAINS = listOf("spotify.com", "spotify.link")

        const val LOCALE_PREFIX = "intl-"
        const val SEPARATOR = " · "
        const val LISTEN_ON_SPOTIFY = " on Spotify. "
        val PLAYLIST_TITLE = Regex(" - playlist by (.+) \\| Spotify$")
    }
}
