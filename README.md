# metascraper-lite

A lightweight Kotlin library that reads a link's metadata (title, description, image, author,
publisher, date, logo and language) from the page's `<head>`, which it downloads and nothing more.
Sites like X, YouTube, Reddit, Instagram and TikTok get rules of their own.

```kotlin
val scraper = MetascraperLite(okHttpClient)
val metadata = scraper.scrape("https://www.theverge.com/tech")
```

Some sites serve their preview images only to crawlers. To load `metadata.image` for them, add
`MetascraperLiteImageInterceptor` to your image loader's `OkHttpClient`:

```kotlin
val imageClient = OkHttpClient.Builder()
    .addInterceptor(MetascraperLiteImageInterceptor())
    .build()
```

## Publishing locally

```sh
./scripts/publish-local.sh
```

This runs the tests and publishes `com.mohannedabuhassira:metascraper-lite:<VERSION_NAME>` (see
`gradle.properties`) to `~/.m2`. An app uses it by adding `mavenLocal()` to its repositories and
depending on that coordinate.
