package com.mohannedabuhassira.linkpreview

/**
 * Receives what [LinkPreview] does for each link: each user agent's answer, failed requests, user
 * agents skipped for being slow, and cache hits. Useful to find out why a preview came out wrong.
 */
public fun interface LinkPreviewLogger {
    /** [error] is the exception behind [message], when there is one. */
    public fun log(message: String, error: Throwable?)

    public companion object {
        /** Prints each message, and its error's stack trace, to standard output. */
        public val DEFAULT: LinkPreviewLogger = LinkPreviewLogger { message, error ->
            println("LinkPreview: $message")
            error?.printStackTrace(System.out)
        }

        /** Logs nothing. */
        public val NONE: LinkPreviewLogger = LinkPreviewLogger { _, _ -> }
    }
}
