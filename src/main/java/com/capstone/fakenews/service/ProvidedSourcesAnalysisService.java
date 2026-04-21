package com.capstone.fakenews.service;

import com.capstone.fakenews.nlp.NlpProcessor;
import com.capstone.fakenews.util.FakeProneSourceRegistry;
import com.capstone.fakenews.util.TrustedSourceRegistry;
import org.jsoup.Jsoup;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Validates user-provided URLs, optional light fetch for text overlap, overlap with scraped hosts.
 */
@Service
public class ProvidedSourcesAnalysisService {

    private final TrustedSourceRegistry trustedSourceRegistry;
    private final FakeProneSourceRegistry fakeProneSourceRegistry;
    private final SourceCredibilityService sourceCredibilityService;
    private final NlpProcessor nlpProcessor;
    private final String userAgent;

    public ProvidedSourcesAnalysisService(
            TrustedSourceRegistry trustedSourceRegistry,
            FakeProneSourceRegistry fakeProneSourceRegistry,
            SourceCredibilityService sourceCredibilityService,
            NlpProcessor nlpProcessor,
            @Value("${app.scraper.user-agent}") String userAgent
    ) {
        this.trustedSourceRegistry = trustedSourceRegistry;
        this.fakeProneSourceRegistry = fakeProneSourceRegistry;
        this.sourceCredibilityService = sourceCredibilityService;
        this.nlpProcessor = nlpProcessor;
        this.userAgent = userAgent;
    }

    public AnalysisResult analyze(
            List<String> providedUrls,
            String newsText,
            String lang,
            Set<String> scrapedHostsNormalized
    ) {
        if (providedUrls == null || providedUrls.isEmpty()) {
            return new AnalysisResult(0, 0, 0, 0, 0, 0.0, 0.0, false, "No URLs provided by the user.");
        }
        Set<String> unique = new LinkedHashSet<>();
        for (String u : providedUrls) {
            if (u != null && !u.isBlank()) {
                unique.add(u.trim());
            }
        }
        if (unique.isEmpty()) {
            return new AnalysisResult(0, 0, 0, 0, 0, 0.0, 0.0, false, "No URLs provided by the user.");
        }

        int trusted = 0;
        int low = 0;
        int unknown = 0;
        int fakeProne = 0;
        double claimAdjust = 0.0;
        List<String> notes = new ArrayList<>();

        List<String> inputTokens = nlpProcessor.preprocess(newsText, lang);
        double maxFetchCosine = 0.0;

        for (String url : unique) {
            if (fakeProneSourceRegistry.isFakeProne(url)) {
                fakeProne++;
                claimAdjust -= 12.0;
                notes.add("Fake-prone list: " + shortUrl(url));
            } else if (trustedSourceRegistry.isTrusted(url)) {
                trusted++;
                claimAdjust += 8.0;
                notes.add("Trusted provided: " + shortUrl(url));
            } else if ("LOW_TRUST".equals(sourceCredibilityService.classify(url))) {
                low++;
                claimAdjust -= 5.0;
                notes.add("Low-trust provided: " + shortUrl(url));
            } else {
                unknown++;
            }

            double c = tryFetchCosine(url, inputTokens, lang);
            if (c >= 0) {
                maxFetchCosine = Math.max(maxFetchCosine, c);
            }
        }

        boolean overlapsScrapedHost = false;
        for (String p : unique) {
            String host = sourceCredibilityService.extractHostDisplay(p).toLowerCase(Locale.ROOT);
            if (!host.isEmpty() && scrapedHostsNormalized.contains(host)) {
                overlapsScrapedHost = true;
                break;
            }
        }
        if (overlapsScrapedHost) {
            claimAdjust += 6.0;
            notes.add("Provided URL host matches a scraped outlet — consistent with web evidence.");
        }

        String summary = String.join(" ", notes);
        if (summary.isBlank()) {
            summary = unique.size() + " provided URL(s) classified.";
        }
        return new AnalysisResult(
                unique.size(),
                trusted,
                low,
                unknown,
                fakeProne,
                claimAdjust,
                maxFetchCosine,
                overlapsScrapedHost,
                summary
        );
    }

    private double tryFetchCosine(String url, List<String> inputTokens, String lang) {
        if (inputTokens.isEmpty()) {
            return -1.0;
        }
        try {
            String u = url;
            if (!u.startsWith("http://") && !u.startsWith("https://")) {
                u = "https://" + u;
            }
            var doc = Jsoup.connect(u)
                    .userAgent(userAgent)
                    .timeout(4500)
                    .followRedirects(true)
                    .get();
            String title = doc.title();
            String meta = "";
            var m = doc.selectFirst("meta[name=description]");
            if (m != null) {
                meta = m.attr("content");
            }
            String body = doc.body() != null ? doc.body().text() : "";
            String combined = title + " " + meta + " " + body;
            String chunk = combined.substring(0, Math.min(8000, combined.length()));
            List<String> pageTokens = nlpProcessor.preprocess(chunk, lang);
            if (pageTokens.isEmpty()) {
                return -1.0;
            }
            List<List<String>> corpus = List.of(inputTokens, pageTokens);
            return nlpProcessor.cosineSimilarityUsingTfidf(inputTokens, pageTokens, corpus);
        } catch (Exception ignored) {
            return -1.0;
        }
    }

    private static String shortUrl(String url) {
        return url.length() > 80 ? url.substring(0, 77) + "…" : url;
    }

    public record AnalysisResult(
            int totalProvided,
            int trustedProvided,
            int lowTrustProvided,
            int unknownProvided,
            int fakeProneProvided,
            double scoreAdjust,
            double maxFetchedPageCosine,
            boolean hostOverlapsScraped,
            String summary
    ) {
    }
}
