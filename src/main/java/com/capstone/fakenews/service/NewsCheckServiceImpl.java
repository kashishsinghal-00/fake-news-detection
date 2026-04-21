package com.capstone.fakenews.service;

import com.capstone.fakenews.dto.MatchedSourceDto;
import com.capstone.fakenews.dto.NewsCheckRequest;
import com.capstone.fakenews.dto.NewsCheckResponse;
import com.capstone.fakenews.exception.NewsProcessingException;
import com.capstone.fakenews.model.SearchResult;
import com.capstone.fakenews.nlp.ConflictDetectorService;
import com.capstone.fakenews.nlp.NlpProcessor;
import com.capstone.fakenews.util.DateEventCorroborationChecker;
import com.capstone.fakenews.util.LanguageDetector;
import com.capstone.fakenews.util.NewsDateExtractor;
import com.capstone.fakenews.util.TrustedSourceRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.regex.Pattern;

@Service
public class NewsCheckServiceImpl implements NewsCheckService {

    private static final Logger logger = LoggerFactory.getLogger(NewsCheckServiceImpl.class);
    private static final Pattern EXPLICIT_DATE_INTENT = Pattern.compile(
            "(?i)\\b(today|tonight|yesterday|tomorrow|on\\s+\\d{1,2}([/-]\\d{1,2}([/-]\\d{2,4})?)?|\\d{1,2}\\s+(january|february|march|april|may|june|july|august|september|october|november|december)|आज|कल|बीते\\s+दिन)\\b"
    );

    private final GoogleScraperService scraperService;
    private final NlpProcessor nlpProcessor;
    private final TrustedSourceRegistry trustedSourceRegistry;
    private final SourceCredibilityService sourceCredibilityService;
    private final LanguageDetector languageDetector;
    private final NewsDateExtractor newsDateExtractor;
    private final ConflictDetectorService conflictDetectorService;
    private final DateEventCorroborationChecker dateEventCorroborationChecker;
    private final ProvidedSourcesAnalysisService providedSourcesAnalysisService;

    public NewsCheckServiceImpl(
            GoogleScraperService scraperService,
            NlpProcessor nlpProcessor,
            TrustedSourceRegistry trustedSourceRegistry,
            SourceCredibilityService sourceCredibilityService,
            LanguageDetector languageDetector,
            NewsDateExtractor newsDateExtractor,
            ConflictDetectorService conflictDetectorService,
            DateEventCorroborationChecker dateEventCorroborationChecker,
            ProvidedSourcesAnalysisService providedSourcesAnalysisService
    ) {
        this.scraperService = scraperService;
        this.nlpProcessor = nlpProcessor;
        this.trustedSourceRegistry = trustedSourceRegistry;
        this.sourceCredibilityService = sourceCredibilityService;
        this.languageDetector = languageDetector;
        this.newsDateExtractor = newsDateExtractor;
        this.conflictDetectorService = conflictDetectorService;
        this.dateEventCorroborationChecker = dateEventCorroborationChecker;
        this.providedSourcesAnalysisService = providedSourcesAnalysisService;
    }

    @Override
    public NewsCheckResponse checkNews(NewsCheckRequest request) {
        String inputNews = request.newsText();
        String lang = languageDetector.detect(inputNews);

        Optional<LocalDate> eventDate = newsDateExtractor.extractFirst(inputNews);
        String searchQuery = buildSearchQuery(inputNews, lang);
        if (eventDate.isPresent()) {
            // Narrow to a 1-day window using after/before to reduce old-event false positives.
            LocalDate d = eventDate.get();
            searchQuery = searchQuery
                    + newsDateExtractor.googleAfterClause(d.minusDays(1))
                    + newsDateExtractor.googleBeforeClause(d.plusDays(1));
            // Also force the date text into the query so results must relate to that day.
            searchQuery = searchQuery + " \"" + d.getDayOfMonth() + " " + d.getMonth().name().toLowerCase(Locale.ROOT) + "\"";
        }

        List<SearchResult> searchResults;
        boolean searchFailed = false;
        try {
            searchResults = scraperService.search(searchQuery, lang);
        } catch (NewsProcessingException ex) {
            // Graceful fallback: don't fail the full request if scraping is temporarily blocked.
            logger.warn("Search retrieval failed, continuing with empty web evidence: {}", ex.getMessage());
            searchResults = List.of();
            searchFailed = true;
        }
        List<String> inputTokens = nlpProcessor.preprocess(inputNews, lang);

        List<List<String>> corpus = new ArrayList<>();
        corpus.add(inputTokens);
        List<List<String>> resultTokenList = searchResults.stream()
                .map(r -> nlpProcessor.preprocess(r.combinedText(), lang))
                .toList();
        corpus.addAll(resultTokenList);

        Set<String> scrapedHosts = new HashSet<>();
        for (SearchResult sr : searchResults) {
            String h = sourceCredibilityService.extractHostDisplay(sr.url()).toLowerCase(Locale.ROOT);
            if (!h.isBlank()) {
                scrapedHosts.add(h);
            }
        }

        List<ScoredResult> scored = new ArrayList<>();
        for (int i = 0; i < searchResults.size(); i++) {
            SearchResult result = searchResults.get(i);
            List<String> resultTokens = resultTokenList.get(i);

            double cosine = nlpProcessor.cosineSimilarityUsingTfidf(inputTokens, resultTokens, corpus);
            double keyword = nlpProcessor.keywordOverlapScore(inputTokens, resultTokens);
            double softOverlap = nlpProcessor.softTextOverlapScore(inputNews, result.combinedText());
            boolean trusted = trustedSourceRegistry.isTrusted(result.url());
            double trustedBoost = trusted ? 0.22 : 0.0;
            double evidenceBoost = computeEvidenceBoost(inputTokens, resultTokens, lang);

            double combined = Math.min(
                    1.0,
                    (0.40 * cosine) + (0.15 * keyword) + (0.20 * softOverlap) + (0.15 * evidenceBoost) + (0.10 * trustedBoost)
            );
            scored.add(new ScoredResult(result, combined, cosine, softOverlap, trusted, keyword, evidenceBoost));
        }

        scored.sort(Comparator.comparingDouble(ScoredResult::score).reversed());

        double maxCosine = scored.stream().mapToDouble(ScoredResult::cosine).max().orElse(0.0);

        List<ScoredResult> topMatches = scored.stream().limit(5).toList();
        List<SearchResult> topResults = topMatches.stream().map(ScoredResult::result).toList();
        List<Double> topCosines = topMatches.stream().map(ScoredResult::cosine).toList();

        ConflictDetectorService.ConflictResult conflict = conflictDetectorService.analyze(topResults, topCosines, 0.22);

        long strongMatches = topMatches.stream().filter(r -> r.score() >= 0.26).count();
        long strongTrustedMatches = topMatches.stream().filter(r -> r.score() >= 0.22 && r.trusted()).count();
        long trustedMatches = topMatches.stream().filter(ScoredResult::trusted).count();
        long corroboratedTrustedMatches = topMatches.stream()
                .filter(ScoredResult::trusted)
                .filter(r -> r.keywordOverlap() >= 0.05 || r.evidenceBoost() >= 0.12 || r.softOverlap() >= 0.12)
                .count();
        long corroboratedMatches = topMatches.stream()
                .filter(r -> r.score() >= 0.12 || r.softOverlap() >= 0.16)
                .count();
        double avgTopScore = topMatches.stream().mapToDouble(ScoredResult::score).average().orElse(0.0);

        int trustedCount = 0;
        int lowCount = 0;
        int unknownCount = 0;
        for (ScoredResult tr : topMatches) {
            String c = sourceCredibilityService.classify(tr.result().url());
            switch (c) {
                case "TRUSTED" -> trustedCount++;
                case "LOW_TRUST" -> lowCount++;
                default -> unknownCount++;
            }
        }

        boolean corroborationLikelyReal = strongTrustedMatches >= 2
                || corroboratedTrustedMatches >= 2
                || (corroboratedMatches >= 3 && trustedMatches >= 1)
                || (trustedMatches >= 2 && strongMatches >= 2)
                || (strongMatches >= 3 && avgTopScore >= 0.32);

        ProvidedSourcesAnalysisService.AnalysisResult providedAnalysis =
                providedSourcesAnalysisService.analyze(request.providedSources(), inputNews, lang, scrapedHosts);

        double combinedClaimAdjust = providedAnalysis.scoreAdjust();
        boolean userFakeProne = providedAnalysis.fakeProneProvided() >= 1;

        double probabilityReal = computeProbabilityReal(
                avgTopScore,
                trustedCount,
                lowCount,
                unknownCount,
                corroboratedMatches,
                corroboratedTrustedMatches,
                trustedMatches,
                corroborationLikelyReal,
                combinedClaimAdjust,
                topMatches.size()
        );
        if (providedAnalysis.maxFetchedPageCosine() > 0.35) {
            probabilityReal = Math.min(100.0, probabilityReal + providedAnalysis.maxFetchedPageCosine() * 12.0);
        }
        probabilityReal = applyTrustedOutletFloor(
                probabilityReal,
                trustedMatches,
                corroboratedMatches,
                avgTopScore,
                userFakeProne
        );

        Boolean dateVerified = null;
        String dateEventNote = "";
        boolean explicitDateIntent = hasExplicitDateIntent(inputNews);
        if (eventDate.isPresent()) {
            var dateCheck = dateEventCorroborationChecker.check(eventDate.get(), searchResults, 10);
            dateVerified = dateCheck.mentionsDateInResults();
            dateEventNote = dateCheck.note();
            // If user provided a date but web snippets don't mention it, downgrade confidence/probability.
            if (explicitDateIntent && !dateVerified) {
                // Soft penalty only: snippets often omit exact date even when event is real.
                probabilityReal = Math.max(0.0, probabilityReal - 10.0);
            }
        }

        // Prevent "trusted outlet exists" from forcing 100% when text match is weak.
        probabilityReal = capByCosine(probabilityReal, maxCosine);

        String dateNote = buildDateNote(eventDate, lang);
        String verdict = mapVerdict(probabilityReal, corroborationLikelyReal, trustedCount, lowCount, userFakeProne, corroboratedMatches);

        String assessment = computeAssessment(
                trustedCount,
                unknownCount,
                lowCount,
                maxCosine,
                probabilityReal,
                conflict.majorConflict(),
                providedAnalysis.fakeProneProvided(),
                trustedMatches,
                corroboratedMatches,
                explicitDateIntent,
                dateVerified
        );
        String detail = buildDetail(assessment, verdict, probabilityReal, maxCosine, conflict, trustedCount, providedAnalysis);
        if (searchFailed) {
            detail = detail + " Web search was temporarily unavailable; decision used limited evidence.";
        }

        double confidence = computeDisplayConfidence(verdict, probabilityReal, avgTopScore);

        List<MatchedSourceDto> sources = topMatches.stream()
                .map(r -> {
                    String url = r.result().url();
                    String cls = sourceCredibilityService.classify(url);
                    return new MatchedSourceDto(
                            r.result().title(),
                            url,
                            Math.round(r.score() * 10000.0) / 100.0,
                            Math.round(r.cosine() * 10000.0) / 10000.0,
                            cls,
                            sourceCredibilityService.tier(url),
                            sourceCredibilityService.credibilityScore(url),
                            sourceCredibilityService.extractHostDisplay(url)
                    );
                })
                .toList();

        logger.info("Assessment={}, verdict={}, maxCosine={}, trusted={}", assessment, verdict, maxCosine, trustedCount);

        return new NewsCheckResponse(
                verdict,
                assessment,
                detail,
                lang,
                confidence,
                Math.round(probabilityReal * 100.0) / 100.0,
                trustedCount,
                unknownCount,
                lowCount,
                eventDate.map(LocalDate::toString).orElse(null),
                dateNote,
                dateVerified,
                dateEventNote,
                request.providedSources().isEmpty()
                        ? "No sources provided by the user."
                        : ("User provided " + request.providedSources().size() + " source URL(s)."),
                providedAnalysis.summary(),
                conflict.majorConflict(),
                conflict.summary(),
                Math.round(maxCosine * 10000.0) / 10000.0,
                sources
        );
    }

    private static String computeAssessment(
            int trustedCount,
            int unknownCount,
            int lowCount,
            double maxCosine,
            double probabilityReal,
            boolean majorConflict,
            int fakeProneProvided,
            long trustedMatchesInTop,
            long corroboratedMatches,
            boolean hasDate,
            Boolean dateVerified
    ) {
        if ((trustedCount >= 2 && maxCosine > 0.6 && !majorConflict)
                || (!majorConflict && probabilityReal >= 78 && maxCosine >= 0.22 && corroboratedMatches >= 3)) {
            return "Likely Real";
        }
        if (hasDate && Boolean.FALSE.equals(dateVerified)) {
            // Date not found in snippets is not enough to call fake by itself.
            return (probabilityReal >= 62 && maxCosine >= 0.18 && !majorConflict) ? "Likely Real" : "Uncertain";
        }
        // Low cosine by itself often means the user text is too short/vague. Don't call it fake if multiple
        // trusted outlets are clearly discussing the topic — return Uncertain instead.
        if (majorConflict
                || (trustedCount == 0 && lowCount >= 3)
                || (fakeProneProvided >= 1 && trustedMatchesInTop == 0)
                || (maxCosine < 0.12 && trustedCount == 0 && unknownCount >= 4)
                || (probabilityReal < 42 && trustedCount == 0)) {
            return "Possibly Fake";
        }
        // Strong trusted majority among top matches.
        if (!majorConflict && trustedCount >= 2 && trustedCount > unknownCount + lowCount && probabilityReal >= 55) {
            return "Likely Real";
        }
        if (probabilityReal >= 65 && maxCosine >= 0.18 && !majorConflict) {
            return "Likely Real";
        }
        // Topic-level corroboration fallback: even with low lexical cosine, multiple outlets discussing same event.
        if (!majorConflict && corroboratedMatches >= 2 && probabilityReal >= 58) {
            return "Likely Real";
        }
        return "Uncertain";
    }

    private static double capByCosine(double p, double maxCosine) {
        if (maxCosine < 0.16) {
            return Math.min(p, 62.0);
        }
        if (maxCosine < 0.22) {
            return Math.min(p, 74.0);
        }
        if (maxCosine < 0.28) {
            return Math.min(p, 86.0);
        }
        return p;
    }

    private static String buildDetail(
            String assessment,
            String verdict,
            double probabilityReal,
            double maxCosine,
            ConflictDetectorService.ConflictResult conflict,
            int trustedCount,
            ProvidedSourcesAnalysisService.AnalysisResult provided
    ) {
        return String.format(
                "%s — internal verdict %s, model P(real)=%.0f%%, max TF‑IDF cosine vs results=%.3f, trusted outlets in top matches=%d. %s %s",
                assessment,
                verdict,
                probabilityReal,
                maxCosine,
                trustedCount,
                conflict.majorConflict() ? conflict.summary() : "",
                provided.totalProvided() > 0 ? "[Provided URLs: " + provided.summary() + "]" : ""
        ).trim();
    }

    private double computeProbabilityReal(
            double avgTopScore,
            int trustedCount,
            int lowCount,
            int unknownCount,
            long corroboratedMatches,
            long corroboratedTrustedMatches,
            long trustedMatches,
            boolean corroborationLikelyReal,
            double claimAdjust,
            int resultCount
    ) {
        double p = 52.0;
        p += avgTopScore * 48.0;
        p += trustedCount * 8.0;
        p += corroboratedTrustedMatches * 7.0;
        p += trustedMatches * 3.5;
        p += Math.min(14.0, corroboratedMatches * 3.5);
        if (corroborationLikelyReal) {
            p += 10.0;
        }
        if (corroboratedMatches >= 3 && avgTopScore >= 0.12) {
            p += 8.0;
        }
        p -= lowCount * 6.0;
        if (trustedCount == 0 && resultCount >= 3 && corroboratedMatches < 2 && avgTopScore < 0.14) {
            p -= Math.min(9.0, unknownCount * 1.5);
        }
        p += claimAdjust;
        p = Math.max(0.0, Math.min(100.0, p));
        return p;
    }

    private double applyTrustedOutletFloor(
            double p,
            long trustedMatches,
            long corroboratedMatches,
            double avgTopScore,
            boolean userClaimedFakeProne
    ) {
        if (userClaimedFakeProne && trustedMatches == 0) {
            return p;
        }
        if (trustedMatches <= 0) {
            return p;
        }
        double floor = 54.0;
        if (trustedMatches >= 2 || corroboratedMatches >= 3) {
            floor = 68.0;
        } else if (avgTopScore >= 0.16) {
            floor = 60.0;
        }
        return Math.max(p, floor);
    }

    private String mapVerdict(
            double probabilityReal,
            boolean corroborationLikelyReal,
            int trustedCount,
            int lowCount,
            boolean userSourceFakeProne,
            long corroboratedMatches
    ) {
        if (userSourceFakeProne && trustedCount == 0 && corroboratedMatches < 2 && probabilityReal < 58) {
            return "ABSOLUTE_FAKE";
        }
        if (probabilityReal >= 80 && (trustedCount >= 2 || corroborationLikelyReal || corroboratedMatches >= 4)) {
            return "ABSOLUTE_TRUE";
        }
        if (probabilityReal >= 56) {
            return "PROBABLE_TRUE";
        }
        if (probabilityReal >= 34) {
            return "PROBABLE_FAKE";
        }
        if (lowCount >= 4 && trustedCount == 0 && corroboratedMatches == 0) {
            return "ABSOLUTE_FAKE";
        }
        return "ABSOLUTE_FAKE";
    }

    private double computeDisplayConfidence(String verdict, double probabilityReal, double avgTopScore) {
        double base = Math.abs(probabilityReal - 50.0) / 50.0 * 45.0 + 40.0;
        base += avgTopScore * 15.0;
        double c = switch (verdict) {
            case "ABSOLUTE_TRUE", "ABSOLUTE_FAKE" -> Math.min(96.0, base + 8.0);
            default -> Math.min(92.0, base);
        };
        return Math.round(c * 100.0) / 100.0;
    }

    private String buildDateNote(Optional<LocalDate> eventDate, String lang) {
        boolean hi = "hi".equalsIgnoreCase(lang);
        if (eventDate.isEmpty()) {
            return hi
                    ? "टेक्स्ट में कोई स्पष्ट तारीख नहीं मिली। खोज केवल शब्दों पर आधारित है।"
                    : "No calendar date detected in the text. Search uses keywords only.";
        }
        LocalDate d = eventDate.get();
        LocalDate today = LocalDate.now();
        if (hi) {
            String note = "तारीख " + d + " मिल गई — Google खोज में `after:` फ़िल्टर जोड़ा गया।";
            if (d.isAfter(today)) {
                note += " ध्यान दें: तारीख आज से आगे है।";
            }
            return note;
        }
        String note = "Detected date " + d + " — Google `after:` filter applied to favour pages from that day onward.";
        if (d.isAfter(today)) {
            note += " Note: date is after today.";
        }
        return note;
    }

    private String buildSearchQuery(String inputNews, String lang) {
        List<String> tokens = nlpProcessor.preprocess(inputNews, lang);
        if (tokens.isEmpty()) {
            return inputNews.length() > 200 ? inputNews.substring(0, 200) : inputNews;
        }
        return tokens.stream().limit(14).collect(Collectors.joining(" "));
    }

    private double computeEvidenceBoost(List<String> inputTokens, List<String> resultTokens, String lang) {
        if (inputTokens.isEmpty() || resultTokens.isEmpty()) {
            return 0.0;
        }
        int minLen = "hi".equalsIgnoreCase(lang) ? 2 : 3;
        Set<String> resultSet = Set.copyOf(resultTokens);
        long informativeMatches = inputTokens.stream()
                .filter(token -> token.length() >= minLen)
                .filter(resultSet::contains)
                .limit(10)
                .count();
        return Math.min(1.0, informativeMatches / 10.0);
    }

    private static boolean hasExplicitDateIntent(String text) {
        if (text == null || text.isBlank()) {
            return false;
        }
        return EXPLICIT_DATE_INTENT.matcher(text).find();
    }

    private record ScoredResult(
            SearchResult result,
            double score,
            double cosine,
            double softOverlap,
            boolean trusted,
            double keywordOverlap,
            double evidenceBoost
    ) {
    }

    // (claimed-source removed: only newsText + optional provided_sources)
}
