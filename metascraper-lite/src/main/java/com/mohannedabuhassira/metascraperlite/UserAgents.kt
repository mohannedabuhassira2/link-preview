package com.mohannedabuhassira.metascraperlite

/** User agents sites answer with their link-preview metadata, for [MetascraperLite.scrape]. */
public object UserAgents {
    /** Used by WhatsApp and Signal. */
    public const val WHATSAPP: String = "WhatsApp/2"

    public const val SLACKBOT: String = "Slackbot-LinkExpanding 1.0 (+https://api.slack.com/robots)"

    /** Facebook's link-preview crawler. Meta's sites serve their fullest metadata and images to it. */
    public const val FACEBOOK_CRAWLER: String = "facebookexternalhit/1.1 (+http://www.facebook.com/externalhit_uatext.php)"

    /**
     * The default: link-preview bots, tried in order. A browser user agent is left out on purpose:
     * sites answer it with their generic app page (e.g. a title of just "Reddit"), and t.co with
     * a meta-refresh page instead of a redirect.
     */
    public val LINK_PREVIEW_BOTS: List<String> = listOf(WHATSAPP, SLACKBOT)
}
