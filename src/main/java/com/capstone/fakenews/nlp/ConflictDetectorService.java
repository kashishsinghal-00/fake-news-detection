package com.capstone.fakenews.nlp;

import com.capstone.fakenews.model.SearchResult;
import org.springframework.stereotype.Component;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Heuristic detection of contradictory framing across scraped snippets (no paid APIs).
 */
@Component
public class ConflictDetectorService {

    private static final Pattern NON_WORD = Pattern.compile("[^a-z0-9\\s]+");
    private static final Set<String> NEGATION_LEX = Set.of(
            "not", "no", "never", "denies", "denied", "refute", "refutes", "refuted", "false", "fake",
            "hoax", "debunk", "debunked", "rumor", "rumour", "unverified", "misleading", "contrary",
            "dispute", "disputes", "rejects", "rejected", "without evidence", "no evidence"
    );
    private static final Set<String> AFFIRM_LEX = Set.of(
            "confirm", "confirms", "confirmed", "announce", "announces", "announced", "report", "reports",
            "reported", "true", "verified", "official", "breaking"
    );

    public ConflictResult analyze(List<SearchResult> results, List<Double> cosineVsInput, double minCosineForPair) {
        if (results == null || results.size() < 2) {
            return new ConflictResult(false, 0.0, "Not enough sources to compare for conflicts.");
        }
        int n = Math.min(results.size(), cosineVsInput.size());
        double[] pol = new double[n];
        for (int i = 0; i < n; i++) {
            pol[i] = polarityScore(results.get(i).combinedText());
        }

        boolean opposingPair = false;
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                if (cosineVsInput.get(i) < minCosineForPair || cosineVsInput.get(j) < minCosineForPair) {
                    continue;
                }
                if (pol[i] * pol[j] < 0 && Math.abs(pol[i] - pol[j]) >= 0.35) {
                    opposingPair = true;
                    break;
                }
            }
            if (opposingPair) {
                break;
            }
        }

        boolean negationSpike = false;
        for (int i = 0; i < n; i++) {
            if (cosineVsInput.get(i) >= minCosineForPair && pol[i] <= -0.45) {
                negationSpike = true;
                break;
            }
        }

        boolean major = opposingPair || negationSpike;
        double severity = major ? (opposingPair && negationSpike ? 1.0 : 0.65) : 0.0;
        String note = major
                ? (opposingPair
                ? "Sources that both align with the headline show opposing sentiment (possible contradictory claims)."
                : "At least one high-similarity result uses strong refutation language — treat as suspicious.")
                : "No strong cross-source contradiction pattern detected.";
        return new ConflictResult(major, severity, note);
    }

    /**
     * Rough polarity in [-1, 1]: negative phrases push down, affirming phrases push up.
     */
    private double polarityScore(String text) {
        if (text == null || text.isBlank()) {
            return 0.0;
        }
        String t = NON_WORD.matcher(Normalizer.normalize(text, Normalizer.Form.NFD)
                .toLowerCase(Locale.ROOT)
                .replaceAll("\\p{M}+", "")).replaceAll(" ").trim();
        if (t.isBlank()) {
            return 0.0;
        }
        int neg = 0;
        int pos = 0;
        for (String w : t.split("\\s+")) {
            if (w.length() < 3) {
                continue;
            }
            if (NEGATION_LEX.contains(w)) {
                neg++;
            }
            if (AFFIRM_LEX.contains(w)) {
                pos++;
            }
        }
        int total = neg + pos;
        if (total == 0) {
            return 0.0;
        }
        return (pos - neg) / (double) Math.max(total, 3);
    }

    public record ConflictResult(boolean majorConflict, double severity01, String summary) {
    }
}
