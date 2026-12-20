package com.mohannedabuhassira.linkpreview

import com.mohannedabuhassira.linkpreview.clean.DateCleaner
import com.mohannedabuhassira.linkpreview.clean.ImageUrlCleaner
import com.mohannedabuhassira.linkpreview.clean.TextCleaner
import com.mohannedabuhassira.linkpreview.clean.UrlCleaner
import com.mohannedabuhassira.linkpreview.fetch.HeadFetcher
import com.mohannedabuhassira.linkpreview.fetch.ReachableUrl
import com.mohannedabuhassira.linkpreview.fetch.UserAgentSelector
import com.mohannedabuhassira.linkpreview.fields.AuthorRules
import com.mohannedabuhassira.linkpreview.fields.DateRules
import com.mohannedabuhassira.linkpreview.fields.DescriptionRules
import com.mohannedabuhassira.linkpreview.fields.ImageRules
import com.mohannedabuhassira.linkpreview.fields.LangRules
import com.mohannedabuhassira.linkpreview.fields.LogoRules
import com.mohannedabuhassira.linkpreview.fields.PublisherRules
import com.mohannedabuhassira.linkpreview.fields.TitleRules
import com.mohannedabuhassira.linkpreview.fields.UrlRules
import com.mohannedabuhassira.linkpreview.page.HtmlTags
import com.mohannedabuhassira.linkpreview.page.Page
import com.mohannedabuhassira.linkpreview.sites.BlueskyRules
import com.mohannedabuhassira.linkpreview.sites.FacebookRules
import com.mohannedabuhassira.linkpreview.sites.InstagramRules
import com.mohannedabuhassira.linkpreview.sites.PinterestRules
import com.mohannedabuhassira.linkpreview.sites.RedditRules
import com.mohannedabuhassira.linkpreview.sites.SiteRules
import com.mohannedabuhassira.linkpreview.sites.SpotifyRules
import com.mohannedabuhassira.linkpreview.sites.TikTokRules
import com.mohannedabuhassira.linkpreview.sites.XRules
import com.mohannedabuhassira.linkpreview.sites.YouTubeRules
import com.mohannedabuhassira.linkpreview.sites.YouTubeVideoIdParser
import kotlinx.coroutines.CancellationException
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import org.jsoup.nodes.Document

/**
 * Reads a page's metadata (title, description, image and so on) from its URL and its `<head>`.
 * Only the `<head>` is downloaded, so a page of hundreds of KB costs a few KB.
 *
 * For each field, the rules for the page's site run first, then the rules for every page.
 *
 * @param httpClient used for every request; redirects are followed as it's configured to.
 */
public class LinkPreview(httpClient: OkHttpClient) {
    private val headFetcher = HeadFetcher(httpClient)

    private val userAgentSelector = UserAgentSelector()

    private val textCleaner = TextCleaner()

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
        FacebookRules(textCleaner),
        BlueskyRules(textCleaner, dateCleaner, imageUrlCleaner),
        SpotifyRules(textCleaner),
        PinterestRules(imageUrlCleaner),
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
            lang = if (site?.readsLang == false) null else langRules.lang(page),
        )
    }
}
