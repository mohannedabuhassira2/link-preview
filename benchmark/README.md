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

- Sites are benchmarked at the same time, and each site's links one after another, so no site gets
  a burst of requests.
- Each library runs on each link in turns, the order swapping every run, and each run gets a new
  OkHttp client, so neither reuses the other's connections or cache. A warm-up fetch runs first.
- **ms**: from the call to its result, the median of the runs.
- **requests**: every HTTP request the library made, redirects and image checks included.
- **KB**: bytes received, response headers and bodies as sent over the network (compressed),
  the median of the runs.
- **title, description, image**: what the first run found.
- **image loads**: whether that image loads for an ordinary client, as an app's image loader
  asks for it with its own user agent: a GET for its first byte that answers with an image. This check isn't timed or
  counted.
- **fields**: how many of title, description and a loading image were found, out of 3.

Both libraries run as they're set up by default.

Results depend on the network and on what each site sends that day, so compare runs made at the
same time.
