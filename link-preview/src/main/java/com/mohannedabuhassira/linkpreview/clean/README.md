# clean

Turns a raw value a rule found on a page into one fit for `Metadata`, or null when it can't be
used. Null is how a rule says "try the next place": every rule in `fields/` and `sites/` runs its
value through a cleaner, and the first value a cleaner keeps wins.

The cleaners follow [metascraper](https://github.com/microlinkhq/metascraper)'s helpers, with the
differences noted below.

## text/

`TextCleaner` cleans titles, descriptions, publishers, authors and languages. Every value has its
whitespace collapsed (`condenseWhitespace` in `Whitespace.kt`), and blank values are rejected.

- **Description:** loses a leading location like "LONDON - ", and trailing dots become "…". A
  description of only dots is rejected.
- **Author:** loses a leading "by " or "@". Links and values over 128 characters are rejected,
  checked after collapsing whitespace.
- **Lang:** a code like "en", "en-US", "en_US" or "eng" becomes a two-letter ISO 639 code.
  Anything else, like "English", is rejected.

Unlike metascraper, quotes are kept as the page wrote them, with no smart quotes.

## url/

- `UrlCleaner` resolves a URL against the page and keeps only http(s) URLs. It removes
  credentials, `utm_*` parameters and `#:~:text=` fragments, and rejects leftovers like
  "undefined". That's what metascraper gets from `normalize-url`'s defaults.
- `ImageUrlCleaner` also rejects video and audio files, as metascraper does, plus known tracking
  pixels and inline `data:` images, which pages use as placeholders.

## date/

- `DateCleaner` reads ISO 8601 dates and four-digit years, and fills in what a date leaves out.
  It also accepts a space for the "T" and offsets like "+0200". A date without an offset is read
  as UTC, where metascraper uses the server's time zone. Written and relative dates like
  "Dec 8 2026" or "3 hours ago" are rejected, where metascraper reads them with `chrono-node`.
- `IsoDates.kt` writes every date as "2026-12-08T00:00:00.000Z", the format of JavaScript's
  `toISOString`, so dates have the same length and sort as text. It uses `kotlin.time`, which,
  unlike `java.time`, works on every Android version.
