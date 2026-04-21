package com.capstone.fakenews.service;

import com.capstone.fakenews.exception.NewsProcessingException;
import com.capstone.fakenews.model.SearchResult;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriUtils;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class GoogleScraperService {

    private static final Logger logger = LoggerFactory.getLogger(GoogleScraperService.class);

    private final String userAgent;
    private final int maxResults;

    public GoogleScraperService(
            @Value("${app.scraper.user-agent}") String userAgent,
            @Value("${app.scraper.max-results}") int maxResults
    ) {
        this.userAgent = userAgent;
        this.maxResults = maxResults;
    }

    @Cacheable(
            cacheNames = "googleSearchCache",
            key = "#query.toLowerCase() + '|' + #uiLanguage",
            unless = "#result == null || #result.isEmpty()"
    )
    public List<SearchResult> search(String query, String uiLanguage) {
        logger.info("Scraping results for query: {} (lang={})", query, uiLanguage);
        boolean hindi = "hi".equalsIgnoreCase(uiLanguage);
        String hl = hindi ? "hi" : "en";
        String gl = hindi ? "in" : "us";
        String acceptLang = hindi ? "hi-IN,hi;q=0.9,en-IN;q=0.8,en;q=0.7" : "en-US,en;q=0.9";
        Map<String, SearchResult> merged = new LinkedHashMap<>();
        String encoded = UriUtils.encode(query, StandardCharsets.UTF_8);

        // 1) Google HTML (best quality when accessible).
        List<String> googleUrls = List.of(
                "https://www.google.com/search?hl=" + hl + "&gl=" + gl + "&num=" + maxResults + "&q=" + encoded,
                "https://www.google.com/search?hl=" + hl + "&gl=" + gl + "&tbm=nws&num=" + maxResults + "&q=" + encoded
        );
        for (String url : googleUrls) {
            try {
                Document doc = Jsoup.connect(url)
                        .userAgent(userAgent)
                        .header("Accept-Language", acceptLang)
                        .header("Referer", "https://www.google.com/")
                        .cookie("CONSENT", "YES+")
                        .timeout(12_000)
                        .get();
                mergeResults(merged, parseGoogleDocument(doc));
                if (merged.size() >= maxResults) {
                    break;
                }
            } catch (Exception ex) {
                logger.warn("Google HTML fetch failed: {}", ex.getMessage());
            }
        }

        // 2) Google News RSS fallback.
        if (merged.isEmpty()) {
            mergeResults(merged, parseGoogleNewsRss(query, hindi));
        }
        // 3) DuckDuckGo HTML fallback.
        if (merged.isEmpty()) {
            mergeResults(merged, parseDuckDuckGo(query, acceptLang));
        }
        // 4) Bing News RSS fallback.
        if (merged.isEmpty()) {
            mergeResults(merged, parseBingNewsRss(query, uiLanguage));
        }

        List<SearchResult> results = new ArrayList<>(merged.values());
        if (results.isEmpty()) {
            throw new NewsProcessingException("Failed to retrieve search results from Google/DuckDuckGo/Bing fallbacks");
        }
        logger.info("Found {} parsed search results", results.size());
        return results;
    }

    public List<SearchResult> search(String query) {
        return search(query, "en");
    }

    private List<SearchResult> parseGoogleDocument(Document doc) {
        Elements cards = doc.select("div.MjjYud, div.g, div.SoaBEf");
        List<SearchResult> results = new ArrayList<>();

        for (Element card : cards) {
            Element anchorEl = card.selectFirst("div.yuRUbf > a[href], a[href]");
            Element titleEl = card.selectFirst("h3, div.mCBkyc");
            Element snippetEl = card.selectFirst("div.VwiC3b, div.GI74Re, span.aCOpRe, div.IsZvec");

            if (anchorEl == null || titleEl == null) {
                continue;
            }

            String cleanUrl = extractUrl(anchorEl.attr("href"));
            if (cleanUrl.isBlank() || isGoogleInternal(cleanUrl)) {
                continue;
            }

            String title = titleEl.text();
            if (title.isBlank()) {
                continue;
            }
            String snippet = snippetEl != null ? snippetEl.text() : "";
            results.add(new SearchResult(title, snippet, cleanUrl));
        }
        return results;
    }

    private String extractUrl(String href) {
        try {
            if (href.startsWith("/url?q=")) {
                int end = href.indexOf("&");
                String encoded = end > 0 ? href.substring(7, end) : href.substring(7);
                return UriUtils.decode(encoded, StandardCharsets.UTF_8);
            }
            if (href.startsWith("http://") || href.startsWith("https://")) {
                return href;
            }
            URI uri = URI.create("https://www.google.com").resolve(href);
            return uri.toString();
        } catch (Exception ignored) {
            return "";
        }
    }

    private boolean isGoogleInternal(String url) {
        String lower = url.toLowerCase();
        return lower.contains("google.com/search")
                || lower.contains("google.com/preferences")
                || lower.contains("google.com/setprefs")
                || lower.contains("accounts.google.com");
    }

    private List<SearchResult> parseGoogleNewsRss(String query, boolean hindi) {
        try {
            String rssUrl = hindi
                    ? "https://news.google.com/rss/search?q=" + UriUtils.encode(query, StandardCharsets.UTF_8) + "&hl=hi-IN&gl=IN&ceid=IN:hi"
                    : "https://news.google.com/rss/search?q=" + UriUtils.encode(query, StandardCharsets.UTF_8) + "&hl=en-US&gl=US&ceid=US:en";
            Document rssDoc = Jsoup.connect(rssUrl)
                    .userAgent(userAgent)
                    .timeout(12_000)
                    .ignoreContentType(true)
                    .get();

            List<SearchResult> rssResults = new ArrayList<>();
            Elements items = rssDoc.select("item");
            for (Element item : items) {
                if (rssResults.size() >= maxResults) {
                    break;
                }
                String title = item.selectFirst("title") != null ? item.selectFirst("title").text() : "";
                String link = item.selectFirst("link") != null ? item.selectFirst("link").text() : "";
                String snippet = item.selectFirst("description") != null ? item.selectFirst("description").text() : "";
                String sourceUrl = item.selectFirst("source") != null ? item.selectFirst("source").attr("url") : "";
                String normalizedLink = normalizeRssLink(link, sourceUrl);
                if (!title.isBlank() && !link.isBlank()) {
                    rssResults.add(new SearchResult(title, snippet, normalizedLink));
                }
            }
            return rssResults;
        } catch (Exception ex) {
            logger.warn("Google News RSS fallback failed: {}", ex.getMessage());
            return List.of();
        }
    }

    private List<SearchResult> parseDuckDuckGo(String query, String acceptLang) {
        try {
            String url = "https://duckduckgo.com/html/?q=" + UriUtils.encode(query, StandardCharsets.UTF_8);
            Document doc = Jsoup.connect(url)
                    .userAgent(userAgent)
                    .header("Accept-Language", acceptLang)
                    .timeout(12_000)
                    .get();
            List<SearchResult> out = new ArrayList<>();
            for (Element card : doc.select("div.result")) {
                if (out.size() >= maxResults) {
                    break;
                }
                Element a = card.selectFirst("a.result__a[href]");
                Element s = card.selectFirst(".result__snippet");
                if (a == null) {
                    continue;
                }
                String title = a.text();
                String href = a.attr("href");
                String link = extractUrl(href);
                if (title.isBlank() || link.isBlank()) {
                    continue;
                }
                String snippet = s != null ? s.text() : "";
                out.add(new SearchResult(title, snippet, link));
            }
            return out;
        } catch (Exception ex) {
            logger.warn("DuckDuckGo fallback failed: {}", ex.getMessage());
            return List.of();
        }
    }

    private List<SearchResult> parseBingNewsRss(String query, String uiLanguage) {
        try {
            String mkt = "hi".equalsIgnoreCase(uiLanguage) ? "en-IN" : "en-US";
            String rssUrl = "https://www.bing.com/news/search?q="
                    + UriUtils.encode(query, StandardCharsets.UTF_8)
                    + "&format=rss&mkt=" + mkt;
            Document rssDoc = Jsoup.connect(rssUrl)
                    .userAgent(userAgent)
                    .timeout(12_000)
                    .ignoreContentType(true)
                    .get();
            List<SearchResult> out = new ArrayList<>();
            for (Element item : rssDoc.select("item")) {
                if (out.size() >= maxResults) {
                    break;
                }
                String title = item.selectFirst("title") != null ? item.selectFirst("title").text() : "";
                String link = item.selectFirst("link") != null ? item.selectFirst("link").text() : "";
                String snippet = item.selectFirst("description") != null ? item.selectFirst("description").text() : "";
                if (!title.isBlank() && !link.isBlank()) {
                    out.add(new SearchResult(title, snippet, link));
                }
            }
            return out;
        } catch (Exception ex) {
            logger.warn("Bing RSS fallback failed: {}", ex.getMessage());
            return List.of();
        }
    }

    private void mergeResults(Map<String, SearchResult> merged, List<SearchResult> incoming) {
        for (SearchResult result : incoming) {
            if (merged.size() >= maxResults) {
                break;
            }
            merged.putIfAbsent(result.url(), result);
        }
    }

    private String normalizeRssLink(String link, String sourceUrl) {
        String resolved = resolveFinalUrl(link);
        if (!resolved.isBlank() && !isGoogleInternal(resolved) && !isGoogleNewsDomain(resolved)) {
            return resolved;
        }
        if (sourceUrl != null && !sourceUrl.isBlank()) {
            return sourceUrl;
        }
        return link;
    }

    private String resolveFinalUrl(String url) {
        try {
            return Jsoup.connect(url)
                    .userAgent(userAgent)
                    .followRedirects(true)
                    .timeout(8_000)
                    .execute()
                    .url()
                    .toString();
        } catch (Exception ex) {
            return "";
        }
    }

    private boolean isGoogleNewsDomain(String url) {
        String lower = url.toLowerCase();
        return lower.contains("news.google.com");
    }
}
