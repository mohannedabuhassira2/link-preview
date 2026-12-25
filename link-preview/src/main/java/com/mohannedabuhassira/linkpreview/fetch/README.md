# fetch

Downloads what the rules read. Only a page's `<head>` is downloaded, never its body.

The fetching follows [unfurl](https://github.com/saket/unfurl): stream the page through jsoup's
`StreamParser` and stop at the end of `<head>`, accept only `text/html` answers, and ask as
several user agents in turn. Staggering the user agents and keeping the best page are this
library's own.

`Calls.kt` runs an OkHttp call as a suspending function that cancels the call with its coroutine,
for both subpackages. It's what OkHttp's `okhttp-coroutines` artifact offers, without the extra
dependency.

## head/

- `HeadFetcher` makes one request as one user agent. It parses the page as it streams and stops
  once `<head>` is complete, so a page of hundreds of KB costs a few KB. A failed request,
  including a connection dropped partway through, gives null.
- `UserAgentFetchRace` asks as each of `UserAgents.DEFAULT`, then the app's extra user agents, as
  sites answer each one differently. They're staggered like Happy Eyeballs (RFC 8305): the next
  one starts when the one before got an incomplete page, got none, or is slow to answer. The first
  page with a title, a description and an image wins and cancels the rest; failing that, the page
  with the most of them.
- `PreviewFields.kt` scores a page by how many of a title, a description and an image it has.
- `UserAgents` lists the default user agents and explains their order.

## ping/

`ReachableUrl` checks whether a URL loads, asking for its first byte only. `YouTubeRules` uses it
to find a video's biggest thumbnail, trying each size from the largest down until one exists.
