# Benchmark: link-preview vs unfurl and metascraper

Compares link-preview with [unfurl](https://github.com/saket/unfurl) and
[metascraper](https://github.com/microlinkhq/metascraper) on every link in [links.tsv](links.tsv):
how long each takes, how much it downloads and what it finds.

metascraper runs on Node, so install its packages once:

```sh
npm install --prefix benchmark/metascraper
```

Then run:

```sh
./gradlew :benchmark:run                # 3 runs a link
./gradlew :benchmark:run --args="5"     # 5 runs a link
```

It writes two sheets, which open in any spreadsheet app:

- [results/benchmark.csv](results/benchmark.csv): a row per link.
- [results/summary.csv](results/summary.csv): a row per library.

To benchmark other links, edit links.tsv: a site, a label and a URL per line, separated by tabs.

## How it measures

- Each host's links are benchmarked one after another, so no site gets a burst of requests, and
  up to 8 hosts at the same time, so timings stay fair.
- Each library runs on each link in turns, and which one goes first rotates with each link and each
  run, so none is always the one to meet a site that hasn't cached the page yet. Each run gets a
  new OkHttp client, so none reuses another's connections or cache, and the host's address is
  looked up before the runs, so none pays the DNS lookup for the others. A warm-up fetch runs
  first.
- **ms**: from the call to its result, the median of the runs.
- **KB**: bytes received, response headers and bodies as sent over the network (compressed),
  the median of the runs.
- **requests** (summary only): every HTTP request the library made, redirects and image checks
  included.
- **title, description, image**: what the first run found.
- **complete** (summary only): links it found a title, a description and an image for. An image
  counts only if it loads for an ordinary client, as an app's image loader asks for it with its own
  user agent: a GET for its first byte that answers with an image. This check isn't timed or
  counted.
- Links a library got no page for, because the site blocked it or failed to load, are left out of
  both sheets, so they compare only pages every library could read. The run lists them as it ends.

Each library runs as it's set up by default. metascraper is set up as its README shows: the whole
page is downloaded, then read with its title, description and image rules and its site rules
([metascraper/extract.js](metascraper/extract.js)). As metascraper leaves fetching to whoever
uses it, the page is asked for as each of link-preview's default user agents in turn until one
gives a complete preview, and the best answer is kept. The download goes through the
same client as the others, so it's timed and counted the same way. metascraper's YouTube and
Spotify rules make requests of their own from Node, which are timed but not counted.

Results depend on the network and on what each site sends that day, so compare runs made at the
same time.
