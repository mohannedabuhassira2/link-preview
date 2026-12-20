package com.mohannedabuhassira.metascraperlite.fetch

import com.mohannedabuhassira.metascraperlite.UserAgents
import com.mohannedabuhassira.metascraperlite.sites.isUrlOnDomains
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/** The user agents a site answers with its fullest link-preview metadata. Not part of metascraper. */
internal class UserAgentSelector {
    fun userAgentsFor(url: String): List<String> {
        val httpUrl = url.trim().toHttpUrlOrNull() ?: return UserAgents.LINK_PREVIEW_BOTS

        return if (isUrlOnDomains(httpUrl, META_DOMAINS)) {
            listOf(UserAgents.FACEBOOK_CRAWLER)
        } else {
            UserAgents.LINK_PREVIEW_BOTS
        }
    }

    private companion object {
        /** Meta's sites serve their metadata and images only to Facebook's crawler. */
        val META_DOMAINS = listOf(
            "facebook.com", "fb.watch", "fb.me", "fb.com", "instagram.com", "threads.net", "threads.com",
        )
    }
}
