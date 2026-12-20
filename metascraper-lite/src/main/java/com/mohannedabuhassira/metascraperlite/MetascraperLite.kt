package com.mohannedabuhassira.metascraperlite

import com.mohannedabuhassira.metascraperlite.clean.DateCleaner
import com.mohannedabuhassira.metascraperlite.clean.ImageUrlCleaner
import com.mohannedabuhassira.metascraperlite.clean.SmartQuotes
import com.mohannedabuhassira.metascraperlite.clean.TextCleaner
import com.mohannedabuhassira.metascraperlite.clean.UrlCleaner
import com.mohannedabuhassira.metascraperlite.fetch.HeadFetcher
import com.mohannedabuhassira.metascraperlite.fetch.ReachableUrl
import com.mohannedabuhassira.metascraperlite.fetch.UserAgentSelector
import com.mohannedabuhassira.metascraperlite.fields.AuthorRules
import com.mohannedabuhassira.metascraperlite.fields.DateRules
import com.mohannedabuhassira.metascraperlite.fields.DescriptionRules
import com.mohannedabuhassira.metascraperlite.fields.ImageRules
import com.mohannedabuhassira.metascraperlite.fields.LangRules
import com.mohannedabuhassira.metascraperlite.fields.LogoRules
import com.mohannedabuhassira.metascraperlite.fields.PublisherRules
import com.mohannedabuhassira.metascraperlite.fields.TitleRules
import com.mohannedabuhassira.metascraperlite.fields.UrlRules
import com.mohannedabuhassira.metascraperlite.page.HtmlTags
import com.mohannedabuhassira.metascraperlite.page.Page
import com.mohannedabuhassira.metascraperlite.sites.InstagramRules
import com.mohannedabuhassira.metascraperlite.sites.RedditRules
import com.mohannedabuhassira.metascraperlite.sites.SiteRules
import com.mohannedabuhassira.metascraperlite.sites.TikTokRules
import com.mohannedabuhassira.metascraperlite.sites.XRules
import com.mohannedabuhassira.metascraperlite.sites.YouTubeRules
import com.mohannedabuhassira.metascraperlite.sites.YouTubeVideoIdParser
import kotlinx.coroutines.CancellationException
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import org.jsoup.nodes.Document

/**
 * A lightweight metascraper: its rules, limited to the steps that need only a page's URL and its
 * `<head>`. Only the `<head>` is downloaded, so a page of hundreds of KB costs a few KB.
 *
 * For each field the matching site package's rule runs first, then metascraper's generic rules,
 * as metascraper does.
 *
 * @param httpClient used for every request; redirects are followed as it's configured to.
 */
public class MetascraperLite(httpClient: OkHttpClient) {
    private val headFetcher = HeadFetcher(httpClient)

    private val userAgentSelector = UserAgentSelector()

    private val textCleaner = TextCleaner(SmartQuotes())

    private val dateCleaner = DateCleaner()

    private val urlCleaner = UrlCleaner()

    private val imageUrlCleaner = ImageUrlCleaner(urlCleaner)

    private val urlRules = UrlRules(urlCleaner)
    private val titleRules = TitleRules(textCleaner)
    private val descriptionRules = DescriptionRules(textCleaner)
    private val imageRules = ImageRules(imageUrlCleaner)
    private val publisherRules = PublisherRules(textCleaner)
    private val authorRules = AuthorRules(textCleaner, dateCleaner)
    private val dateRules = DateRules(dateCleaner)
    private val logoRules = LogoRules(imageUrlCleaner)
    private val langRules = LangRules(textCleaner)

    private val sites: List<SiteRules> = listOf(
        XRules(textCleaner, dateCleaner, urlCleaner, imageUrlCleaner),
        RedditRules(textCleaner, imageUrlCleaner),
        YouTubeRules(ReachableUrl(httpClient), YouTubeVideoIdParser(), textCleaner, dateCleaner),
        InstagramRules(textCleaner, imageUrlCleaner),
        TikTokRules(textCleaner, imageUrlCleaner),
    )

    /**
     * Fetches [url]'s `<head>` and reads it. [userAgents] are tried in order, each starting a
     * second after the one before; the first page with a title or description wins. By default
     * they're picked for the site: Facebook's crawler for Meta's sites, link-preview bots for the
     * rest. When no page can be fetched, only the rules that work from the URL alone give values.
     * Never throws, except to cancel.
     */
    public suspend fun scrape(url: String, userAgents: List<String>? = null): Metadata {
        val head = try {
            headFetcher.fetch(url, userAgents ?: userAgentSelector.userAgentsFor(url))
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
        return extract(url, head)
    }

    /** Reads [head], the `<head>` of the page at [url], or only the URL when it's null. */
    internal suspend fun extract(url: String, head: Document?): Metadata {
        val requestedUrl = url.trim().toHttpUrlOrNull() ?: return Metadata(url = url)
        val pageUrl = head?.baseUri()?.toHttpUrlOrNull() ?: requestedUrl
        val document = head ?: Document.createShell(pageUrl.toString())
        val page = Page(url = pageUrl, requestedUrl = requestedUrl, tags = HtmlTags.from(document))
        val site = sites.firstOrNull { it.test(pageUrl) }

        return Metadata(
            url = site?.url(page) ?: urlRules.url(page),
            title = site?.title(page) ?: titleRules.title(page),
            description = site?.description(page) ?: descriptionRules.description(page),
            image = site?.image(page) ?: imageRules.image(page),
            publisher = site?.publisher(page) ?: publisherRules.publisher(page),
            author = site?.author(page) ?: authorRules.author(page),
            date = site?.date(page) ?: dateRules.date(page),
            logo = site?.logo(page) ?: logoRules.logo(page),
            lang = langRules.lang(page),
        )
    }
}
