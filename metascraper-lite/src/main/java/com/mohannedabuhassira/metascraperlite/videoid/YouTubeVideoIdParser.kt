package com.mohannedabuhassira.metascraperlite.videoid

import java.net.URLDecoder

/**
 * A YouTube video's ID from any of its link forms, ported from the YouTube part of get-video-id 3,
 * the package metascraper-youtube uses. It matches on the URL as text, as get-video-id does,
 * trying each link form in get-video-id's order; the first that matches decides.
 */
internal class YouTubeVideoIdParser {
    fun parse(url: String): String? {
        val link = followGoogleRedirect(normalize(url)) ?: return null
        if (!YOUTUBE.containsMatchIn(link)) {
            return null
        }

        return idFrom(withoutTimeAndProtocol(link))?.ifEmpty { null }
    }

    /**
     * Each link form, in get-video-id's order. A channel link like "/user/name" ends the search
     * with no ID, before the forms after it are tried.
     */
    private fun idFrom(link: String): String? =
        idAfter(SHORT_LINK, link) // youtu.be/ID, y2u.be/ID, youtube://ID
            ?: idAfter(SHORTS, link) // /shorts/ID
            ?: idFromQuery(link) // ?v=ID, ?vi=ID
            ?: idAfter(VIDEO_PATH, link) // /v/ID, /vi/ID, /watch/ID
            ?: idAfter(ANIMATED_THUMBNAIL, link) // i.ytimg.com/an_webp/ID/…
            ?: idAfter(E_PATH, link) // /e/ID
            ?: idAfter(EMBED, link) // /embed/ID
            ?: if (CHANNEL.containsMatchIn(link)) {
                null
            } else {
                idFromUserPath(link) // /user/name/…/ID
                    ?: idFromAttributionLink(link) // /attribution_link?…v%3DID
                    ?: idAfter(LIVE, link) // /live/ID
            }

    private fun idAfter(marker: Regex, link: String): String? =
        if (marker.containsMatchIn(link)) {
            link.split(marker)
                .getOrNull(1)
                ?.let(::stripParameters)
        } else {
            null
        }

    private fun idFromQuery(link: String): String? =
        if (V_PARAMETER.containsMatchIn(link)) {
            link.split(V_PARAMETER)
                .getOrNull(1)
                ?.substringBefore('&')
                ?.let(::stripParameters)
        } else {
            null
        }

    private fun idFromUserPath(link: String): String? =
        if (USER_PATH.containsMatchIn(link)) {
            stripParameters(link.split('/').last())
        } else {
            null
        }

    private fun idFromAttributionLink(link: String): String? =
        ATTRIBUTION_LINK.find(link)
            ?.groupValues
            ?.get(1)
            ?.let(::stripParameters)

    private fun normalize(url: String): String =
        url.trim()
            .replaceFirst("-nocookie", "")
            .replaceFirst("/www.", "/")

    private fun followGoogleRedirect(link: String): String? {
        if (!link.contains("//google")) {
            return link
        }

        val target = GOOGLE_REDIRECT_TARGET.find(link)?.groupValues?.get(1) ?: return link
        return decodeUriComponent(target)
    }

    /**
     * JavaScript `decodeURIComponent`: unlike [URLDecoder], it keeps "+" as is. Null for a
     * malformed escape, where JavaScript throws.
     */
    private fun decodeUriComponent(value: String): String? =
        try {
            URLDecoder.decode(value.replace("+", "%2B"), "UTF-8")
        } catch (_: IllegalArgumentException) {
            null
        }

    private fun withoutTimeAndProtocol(link: String): String =
        link.replace(TIMESTAMP, "")
            .replace(PROTOCOL, "")

    private fun stripParameters(value: String): String =
        value.substringBefore('?')
            .substringBefore('/')
            .substringBefore('&')

    private companion object {
        val YOUTUBE = Regex("youtube|youtu\\.be|y2u\\.be|i.ytimg\\.")
        val GOOGLE_REDIRECT_TARGET = Regex("url=([^&]+)&")
        val TIMESTAMP = Regex("#t=.*$")
        val PROTOCOL = Regex("^https?://")

        val SHORT_LINK = Regex("youtube://|youtu\\.be/|y2u\\.be/")
        val SHORTS = Regex("/shorts/")
        val V_PARAMETER = Regex("v=|vi=")
        val VIDEO_PATH = Regex("/v/|/vi/|/watch/")
        val ANIMATED_THUMBNAIL = Regex("/an_webp/")
        val E_PATH = Regex("/e/")
        val EMBED = Regex("/embed/")
        val CHANNEL = Regex("/user/([a-zA-Z\\d]*)$")
        val USER_PATH = Regex("/user/(?!.*videos)")
        val ATTRIBUTION_LINK = Regex("/attribution_link\\?.*v%3D([^%&]*)(%26|&|$)")
        val LIVE = Regex("/live/")
    }
}
