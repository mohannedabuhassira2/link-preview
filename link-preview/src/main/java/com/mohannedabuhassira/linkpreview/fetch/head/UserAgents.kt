package com.mohannedabuhassira.linkpreview.fetch.head

/** User agents sites answer with their metadata, tried in turn by [UserAgentFetchRace]. */
internal object UserAgents {
    const val SLACKBOT: String = "Slackbot-LinkExpanding 1.0 (+https://api.slack.com/robots)"

    const val WHATSAPP: String = "WhatsApp/2"

    const val CHROME_MOBILE: String =
        "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/143.0.0.0 Mobile Safari/537.36"

    const val LINK_PREVIEW: String = "LinkPreview/1.0"

    /**
     * The default, tried in order: sites answer each one differently, and the most complete answer
     * wins. The link-preview bots go first: their apps show the page's image to people, so sites
     * send them images any client can load. The browser comes after them, for sites that answer
     * neither bot, as many sites answer a browser with only their generic app page (e.g. a title of
     * just "Reddit"). The library's own name goes last: some sites, such as Threads, send their full
     * metadata only to a plain HTTP client.
     */
    val DEFAULT: List<String> = listOf(SLACKBOT, WHATSAPP, CHROME_MOBILE, LINK_PREVIEW)
}
