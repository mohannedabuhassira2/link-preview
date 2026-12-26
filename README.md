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

## The story

link-preview started inside [Bookmark Me](https://github.com/mohannedabuhassira2/bookmark-me), an
Android app I began in early December 2026 with a simple goal: share a link to the app and get a
clean preview card back.

The first version fetched pages with [unfurl](https://github.com/saket/unfurl) and displayed
whatever it found. That worked well for blogs and news sites, but failed on the links I actually
save—YouTube, Instagram, and TikTok routinely returned a generic "YouTube" title and no image.

To fix this, I wrote custom extractors one site at a time: YouTube and Facebook first, followed by
Instagram, Reddit, Threads, X, and TikTok. Each one was a brittle pile of regexes with a safe
fallback, while anything unsupported landed in an "Other" tab. The extractors kept growing—and kept
breaking.

Looking for a cleaner architecture, I studied [metascraper](https://github.com/microlinkhq/metascraper),
a Node.js library that resolves metadata through ordered fallback rules ([Open Graph](https://ogp.me),
[Twitter Cards](https://developer.x.com/en/docs/x-for-websites/cards/overview/abouts-cards),
[JSON-LD](https://json-ld.org), plain meta tags) paired with site-specific overrides. I rewrote my
extractors around that model as a post-processing step after unfurl.

Once the rules did most of the heavy lifting, unfurl itself became the bottleneck. I dug into its
internals and ported its fetching strategy: stream only up to the closing `</head>` tag—turning a
multi-hundred-kilobyte page into a few kilobytes—and rotate through multiple user agents. Combined
with a lightweight Kotlin take on metascraper's head-only rules, this became metascraper-lite, which
I extracted into its own repository.

A direct port proved too bloated and hard to follow, so I kept the core ideas from both libraries,
rewrote everything from scratch in idiomatic Kotlin and [OkHttp](https://github.com/square/okhttp),
and renamed it link-preview. Today, it:

* **Streams minimally:** Reads only the `<head>` whenever possible.
* **Rotates user agents:** Queries pages as preview bots ([Slackbot](https://api.slack.com/robots),
  WhatsApp) and a standard browser in turn, keeping the richest result.
* **Prioritizes smartly:** Runs site-specific rules before generic fallbacks.
* **Filters noise:** Rejects tracking pixels and video files masquerading as images.

To verify the rewrite actually paid off, I [benchmarked](benchmark) link-preview against unfurl and
metascraper across 500 real-world links—articles, homepages, blogs, GitHub repos, and the social
platforms I save most. link-preview gives a similar download size to unfurl and roughly four times
less than metascraper, while providing metadata similar to metascraper's and better than unfurl's.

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
