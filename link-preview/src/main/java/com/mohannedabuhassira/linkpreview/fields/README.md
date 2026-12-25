# fields

The rules for every page: one class per `Metadata` field. They run after the rules for the page's
site in `sites/`, for each field that site's rules leave empty.

Each rule tries places in order and keeps the first value its cleaner accepts (`firstOf` in
`FirstOf.kt`, which `sites/` uses too). Where the places fall into groups, the rule reads as those
groups, for example `modifiedDate ?: publishedDate ?: anyDate`.

The rules are grouped like `clean/`, by the cleaner they use:

- `text/`: title, description, author, publisher and language, cleaned by `TextCleaner`.
- `url/`: the page's URL, image and logo, cleaned by `UrlCleaner` and `ImageUrlCleaner`.
- `date/`: the date, cleaned by `DateCleaner`.

## Following metascraper

The places and their order follow [metascraper](https://github.com/microlinkhq/metascraper)'s
rules, minus every rule that reads the page's body, since only `<head>` is downloaded. The
differences:

- **Publisher:** a declared name (JSON-LD, `og:site_name`, app names and so on) is kept as it is.
  Failing that, a name is guessed from the part of `<title>` after its last separator: "-", "|",
  "–", "—", "·" or "•" with spaces around it. A guess is kept only when it names the page's
  registered domain, as "The Verge" does theverge.com. metascraper doesn't check guesses, and
  splits titles only on "-" and "|".
- **Logo:** a declared logo, then a square JSON-LD logo, then the site's icons: the touch icon
  first, then the favicon, the biggest of each by its `sizes`. The icons are a simple version of
  `metascraper-logo-favicon`, with no checks that the icon loads and no guessing of
  `/favicon.ico`, to avoid extra requests.
- **Date:** the modified date wins over the published date, as in metascraper.
