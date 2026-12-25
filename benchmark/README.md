# Benchmark: link-preview vs unfurl

Compares link-preview with [unfurl](https://github.com/saket/unfurl) on every link in
[links.tsv](links.tsv): how long each takes, how much it downloads and what it finds.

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
- Each library runs on each link in turns, the order swapping every run, and each run gets a new
  OkHttp client, so neither reuses the other's connections or cache. A warm-up fetch runs first.
- **ms**: from the call to its result, the median of the runs.
- **KB**: bytes received, response headers and bodies as sent over the network (compressed),
  the median of the runs.
- **requests** (summary only): every HTTP request the library made, redirects and image checks
  included.
- **title, description, image**: what the first run found.
- **missing**: the fields it didn't find. An image counts only if it loads for an ordinary client,
  as an app's image loader asks for it with its own user agent: a GET for its first byte that
  answers with an image. This check isn't timed or counted.
- **complete** (summary only): links with nothing missing.

Both libraries run as they're set up by default.

Results depend on the network and on what each site sends that day, so compare runs made at the
same time.
