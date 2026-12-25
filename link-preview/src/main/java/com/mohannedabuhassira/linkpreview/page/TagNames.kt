package com.mohannedabuhassira.linkpreview.page

/** `<link rel>` values the rules read. */
internal object LinkRels {
    const val APPLE_TOUCH_ICON = "apple-touch-icon"
    const val CANONICAL = "canonical"
    const val ICON = "icon"
    const val SHORTCUT_ICON = "shortcut icon"
}

/** `<meta>` names and properties the rules read. */
internal object MetaTags {
    const val OG_TITLE = "og:title"
    const val OG_DESCRIPTION = "og:description"
    const val OG_IMAGE = "og:image"
    const val OG_IMAGE_SECURE_URL = "og:image:secure_url"
    const val OG_IMAGE_URL = "og:image:url"
    const val OG_SITE_NAME = "og:site_name"
    const val OG_URL = "og:url"
    const val OG_LOGO = "og:logo"
    const val OG_LOCALE = "og:locale"
    const val TWITTER_URL = "twitter:url"
    const val TWITTER_CREATOR = "twitter:creator"
    const val DATE = "date"
    const val AUTHOR = "author"
    const val ARTICLE_AUTHOR = "article:author"
    const val TWITTER_TITLE = "twitter:title"
    const val TWITTER_DESCRIPTION = "twitter:description"
    const val TWITTER_IMAGE = "twitter:image"
    const val TWITTER_IMAGE_SRC = "twitter:image:src"
    const val TWITTER_APP_NAME_IPHONE = "twitter:app:name:iphone"
    const val TWITTER_APP_NAME_IPAD = "twitter:app:name:ipad"
    const val TWITTER_APP_NAME_GOOGLE_PLAY = "twitter:app:name:googleplay"
    const val DESCRIPTION = "description"
    const val PUBLISHER = "publisher"
    const val APPLICATION_NAME = "application-name"
    const val APP_TITLE = "app-title"
    const val APP_NAME = "app_name"
}

/** `<meta itemprop>` names the rules read. */
internal object ItemProps {
    const val DESCRIPTION = "description"
    const val IMAGE = "image"
}

/**
 * JSON-LD paths the rules read: keys joined by dots, with array indexes as numbers ("image.0.url").
 */
internal object JsonLdPaths {
    const val HEADLINE = "headline"
    const val ARTICLE_BODY = "articleBody"
    const val DESCRIPTION = "description"
    const val FIRST_IMAGE_URL = "image.0.url"
    const val IMAGE_URL = "image.url"
    const val IMAGE = "image"
    const val PUBLISHER_NAME = "publisher.name"
    const val PUBLISHER = "publisher"
    const val AUTHOR_NAME = "author.name"
    const val BRAND_NAME = "brand.name"
    const val DATE_MODIFIED = "dateModified"
    const val DATE_PUBLISHED = "datePublished"
    const val DATE_CREATED = "dateCreated"
    const val BRAND_LOGO = "brand.logo"
    const val ORGANIZATION_LOGO = "organization.logo"
    const val PLACE_LOGO = "place.logo"
    const val PRODUCT_LOGO = "product.logo"
    const val SERVICE_LOGO = "service.logo"
    const val PUBLISHER_LOGO = "publisher.logo"
    const val LOGO_URL = "logo.url"
    const val LOGO = "logo"
    const val MAIN_ENTITY_DESCRIPTION = "mainEntity.description"
    const val MAIN_ENTITY_IMAGE = "mainEntity.image.contentUrl"
    const val NAME = "name"
}
