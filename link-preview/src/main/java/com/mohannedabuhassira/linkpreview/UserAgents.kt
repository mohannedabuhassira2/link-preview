package com.mohannedabuhassira.linkpreview

/** User agents of the link-preview bots sites answer with their metadata, for [LinkPreview]. */
public object UserAgents {
    public const val WHATSAPP: String = "WhatsApp/2"

    public const val SLACKBOT: String = "Slackbot-LinkExpanding 1.0 (+https://api.slack.com/robots)"

    public const val FACEBOOK: String = "facebookexternalhit/1.1 (+http://www.facebook.com/externalhit_uatext.php)"

    /**
     * The default, tried in order: sites answer each bot differently, and the most complete answer
     * wins. A browser user agent is left out on purpose: sites answer it with their generic app
     * page (e.g. a title of just "Reddit"), and t.co with a meta-refresh page instead of a redirect.
     */
    public val LINK_PREVIEW_BOTS: List<String> = listOf(WHATSAPP, SLACKBOT, FACEBOOK)
}
