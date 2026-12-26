'use strict'

// Runs metascraper on pages the benchmark downloaded. Each line on stdin is a JSON
// { id, url, html }, and each answer on stdout is a JSON { id, title, description, image },
// in whatever order the pages finish.

const readline = require('readline')

const metascraper = require('metascraper')([
  // Site rules first, as metascraper's README sets them up, then the general ones.
  require('metascraper-x')(),
  require('metascraper-youtube')(),
  require('metascraper-instagram')(),
  require('metascraper-tiktok')(),
  require('metascraper-reddit')(),
  require('metascraper-spotify')(),
  require('metascraper-bluesky')(),
  require('metascraper-pinterest')(),
  require('metascraper-title')(),
  require('metascraper-description')(),
  require('metascraper-image')()
])

const answer = value => process.stdout.write(JSON.stringify(value) + '\n')

// A rule that fails outside of metascraper's own promise, such as a site rule's request, mustn't
// stop the pages still being read.
process.on('unhandledRejection', error => console.error('unhandled rejection:', error))
process.on('uncaughtException', error => console.error('uncaught exception:', error))

readline.createInterface({ input: process.stdin }).on('line', async line => {
  const { id, url, html } = JSON.parse(line)
  try {
    const { title, description, image } = await metascraper({ url, html })
    answer({ id, title, description, image })
  } catch (error) {
    answer({ id, error: String(error) })
  }
})
