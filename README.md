# link-preview

A lightweight Kotlin library that reads a link's metadata (title, description, image, author,
site name, date, logo and language) from the page's `<head>`, which it downloads and nothing more.
Sites like X, YouTube, Reddit, Instagram, TikTok, Facebook and Spotify get rules of their own.

```kotlin
val linkPreview = LinkPreview()
val metadata = linkPreview.scrape("https://www.theverge.com/tech")
```

Pass your app's own `OkHttpClient` to share its connections, cache and interceptors:
`LinkPreview(okHttpClient)`.

Pages are fetched as link-preview bots and then a browser, in turn, and the most complete answer
wins. These are `UserAgents.DEFAULT`. Add your own after them:

```kotlin
val linkPreview = LinkPreview(okHttpClient, userAgents = UserAgents.DEFAULT + "MyBot/1.0")
```

`metadata.imageUrl` is the image the page gives that user agent. It isn't checked to load: let
your image loader handle one that fails.

## How it got here

link-preview started inside BookmarkMe, an Android bookmarking app, as the part that turns a shared
link into a card. The first version fetched pages with
[unfurl](https://github.com/saket/unfurl) and added a hand-written extractor for each site it
supported: YouTube, Facebook, Instagram, Reddit, Threads, X and TikTok. As those extractors grew,
they were reworked to follow [metascraper](https://github.com/microlinkhq/metascraper)'s rules, run
as a step after unfurl. Once those rules did most of the work, unfurl was replaced by a small Kotlin
take on metascraper's `<head>`-only rules, called metascraper-lite, which then moved out of the app
into its own repository. From there it grew into a library of its own: it kept the ideas, rewrote
the rest in plain Kotlin, and was renamed link-preview.

## Inspiration

### unfurl

[unfurl](https://github.com/saket/unfurl) by [Saket Narayan](https://github.com/saket) was the first
engine behind BookmarkMe's link cards, and its approach to fetching lives on here: download a page
only up to the end of its `<head>`, so a page of hundreds of KB costs a few KB, and read the
preview from the tags found there. Like unfurl, it streams the page through jsoup's `StreamParser`,
accepts only `text/html` answers, and asks as several user agents in turn. Staggering them and
keeping the most complete page are its own.

### metascraper

[metascraper](https://github.com/microlinkhq/metascraper) by [Microlink](https://microlink.io), a
Node.js library that gets metadata out of any web page, shapes how this library picks each value:

- Every field has an ordered list of places to look (Open Graph, Twitter cards, JSON-LD, plain meta
  tags and so on), and the first value that passes cleaning wins. Those orders and selectors
  follow metascraper's rules, minus the ones that read the page's body.
- Sites that need special handling get their own rules, which run before the generic ones.
- Junk is turned away early: tracking pixels, videos posing as images, blank or placeholder text.

Where it differs on purpose:

- A site name guessed from the page's title is kept only when it names the page's domain, and
  more separators count ("—", "·" and others, not just "-" and "|").
- A page without a declared logo gets its touch icon or favicon, the biggest one it links to, with
  no extra requests to check that it loads.
- Site rules that read the page's body are left out too, and Spotify is read from its page rather
  than from an extra request to its embed page.
- Quotes are kept as the page wrote them, with no smart quotes.
- A date without an offset is read as UTC, and written or relative dates like "3 hours ago" aren't
  read at all.

It isn't a port of either. metascraper works on a whole page that's handed to it; link-preview
fetches the page itself, reads only its `<head>`, and is written for Kotlin and OkHttp from the
start, so its cleaning and URL handling are its own.

## Publishing locally

```sh
./scripts/publish-local.sh
```

This runs the tests and publishes `com.mohannedabuhassira:link-preview:<VERSION_NAME>` (see
`gradle.properties`) to `~/.m2`. An app uses it by adding `mavenLocal()` to its repositories and
depending on that coordinate.
