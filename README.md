# metascraper-lite

A lightweight Kotlin port of [metascraper](https://github.com/microlinkhq/metascraper): its rules,
run on just a page's `<head>`, which it downloads and nothing more.

```kotlin
val metascraper = MetascraperLite(okHttpClient)
val metadata = metascraper.scrape("https://www.theverge.com/tech")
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
