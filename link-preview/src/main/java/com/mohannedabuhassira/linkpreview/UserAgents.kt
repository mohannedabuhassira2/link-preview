package com.mohannedabuhassira.linkpreview

/** User agents sites answer with their metadata, for [LinkPreview]. */
internal object UserAgents {
    const val CHROME_MOBILE: String =
        "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/143.0.0.0 Mobile Safari/537.36"

    const val WHATSAPP: String = "WhatsApp/2"

    const val SLACKBOT: String = "Slackbot-LinkExpanding 1.0 (+https://api.slack.com/robots)"

    /**
     * The default, tried in order: sites answer each one differently, and the most complete answer
     * wins. The link-preview bots go first: their apps show the page's image to people, so sites
     * send them images any client can load. The browser goes last, for sites that answer neither
     * bot, as many sites answer a browser with only their generic app page (e.g. a title of just
     * "Reddit").
     */
    val DEFAULT: List<String> = listOf(SLACKBOT, WHATSAPP, CHROME_MOBILE)
}
