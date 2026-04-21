package com.capstone.fakenews.nlp;

import org.springframework.stereotype.Component;

import java.text.Normalizer;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Component
public class NlpProcessor {

    private static final Pattern NON_LATIN_ALNUM = Pattern.compile("[^a-z0-9\\s]");
    private static final Pattern NON_DEVANAGARI = Pattern.compile("[^\\p{IsDevanagari}\\s]");

    private static final Set<String> STOPWORDS_EN = Set.of(
            "a", "an", "and", "are", "as", "at", "be", "by", "for", "from",
            "has", "he", "in", "is", "it", "its", "of", "on", "that", "the",
            "to", "was", "were", "will", "with", "this", "these", "those", "or",
            "if", "but", "about", "into", "than", "too", "very"
    );

    private static final Set<String> STOPWORDS_HI = Set.of(
            "और", "का", "की", "के", "को", "में", "से", "पर", "है", "हैं", "हो", "या",
            "इस", "उस", "वह", "भी", "न", "नहीं", "लिए", "जो", "तक", "व", "एक", "कि",
            "थी", "था", "थे", "गया", "गई", "कर", "किया", "हुआ", "हुई", "अब", "जब",
            "सभी", "कुछ", "फिर", "वहां", "यहां", "जैसे", "दिन", "साल"
    );

    public List<String> preprocess(String text) {
        return preprocess(text, "en");
    }

    public List<String> preprocess(String text, String language) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        if ("hi".equalsIgnoreCase(language)) {
            return preprocessHindi(text);
        }
        return preprocessEnglish(text);
    }

    private List<String> preprocessEnglish(String text) {
        String normalized = NON_LATIN_ALNUM.matcher(text.toLowerCase(Locale.ROOT)).replaceAll(" ");
        return Arrays.stream(normalized.split("\\s+"))
                .filter(token -> !token.isBlank())
                .filter(token -> !STOPWORDS_EN.contains(token))
                .map(this::stemEnglish)
                .filter(token -> token.length() > 1)
                .toList();
    }

    private List<String> preprocessHindi(String text) {
        String n = Normalizer.normalize(text, Normalizer.Form.NFC);
        String cleaned = NON_DEVANAGARI.matcher(n).replaceAll(" ");
        return Arrays.stream(cleaned.split("\\s+"))
                .map(String::trim)
                .filter(t -> !t.isBlank())
                .filter(t -> !STOPWORDS_HI.contains(t))
                .filter(t -> t.length() > 1)
                .toList();
    }

    public double keywordOverlapScore(List<String> a, List<String> b) {
        if (a.isEmpty() || b.isEmpty()) {
            return 0.0;
        }
        Set<String> sa = new HashSet<>(a);
        Set<String> sb = new HashSet<>(b);
        Set<String> inter = new HashSet<>(sa);
        inter.retainAll(sb);
        Set<String> union = new HashSet<>(sa);
        union.addAll(sb);
        return union.isEmpty() ? 0.0 : (double) inter.size() / union.size();
    }

    /**
     * Softer overlap on lightly normalized raw words (keeps names/entities better than heavy NLP).
     */
    public double softTextOverlapScore(String a, String b) {
        if (a == null || b == null || a.isBlank() || b.isBlank()) {
            return 0.0;
        }
        Set<String> sa = lightWordSet(a);
        Set<String> sb = lightWordSet(b);
        if (sa.isEmpty() || sb.isEmpty()) {
            return 0.0;
        }
        Set<String> inter = new HashSet<>(sa);
        inter.retainAll(sb);
        Set<String> union = new HashSet<>(sa);
        union.addAll(sb);
        return union.isEmpty() ? 0.0 : (double) inter.size() / union.size();
    }

    private Set<String> lightWordSet(String text) {
        String n = Normalizer.normalize(text, Normalizer.Form.NFC)
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{Nd}\\s]", " ");
        Set<String> out = new HashSet<>();
        for (String w : n.split("\\s+")) {
            if (w.length() >= 3) {
                out.add(w);
            }
        }
        return out;
    }

    public double cosineSimilarityUsingTfidf(List<String> sourceTokens, List<String> targetTokens, List<List<String>> corpus) {
        if (sourceTokens.isEmpty() || targetTokens.isEmpty()) {
            return 0.0;
        }
        Set<String> vocab = corpus.stream().flatMap(Collection::stream).collect(Collectors.toSet());
        Map<String, Double> sourceVector = tfidfVector(sourceTokens, corpus, vocab);
        Map<String, Double> targetVector = tfidfVector(targetTokens, corpus, vocab);
        return cosineSimilarity(sourceVector, targetVector);
    }

    private Map<String, Double> tfidfVector(List<String> doc, List<List<String>> corpus, Set<String> vocab) {
        Map<String, Long> tfRaw = doc.stream().collect(Collectors.groupingBy(t -> t, Collectors.counting()));
        Map<String, Double> vector = new HashMap<>();
        for (String term : vocab) {
            double tf = tfRaw.getOrDefault(term, 0L) / (double) Math.max(doc.size(), 1);
            double idf = computeIdf(term, corpus);
            vector.put(term, tf * idf);
        }
        return vector;
    }

    private double computeIdf(String term, List<List<String>> corpus) {
        long docsWithTerm = corpus.stream().filter(d -> d.contains(term)).count();
        return Math.log((1.0 + corpus.size()) / (1.0 + docsWithTerm)) + 1.0;
    }

    private double cosineSimilarity(Map<String, Double> v1, Map<String, Double> v2) {
        double dot = 0.0;
        double norm1 = 0.0;
        double norm2 = 0.0;
        for (String key : v1.keySet()) {
            double x = v1.getOrDefault(key, 0.0);
            double y = v2.getOrDefault(key, 0.0);
            dot += x * y;
            norm1 += x * x;
            norm2 += y * y;
        }
        if (norm1 == 0 || norm2 == 0) {
            return 0.0;
        }
        return dot / (Math.sqrt(norm1) * Math.sqrt(norm2));
    }

    private String stemEnglish(String token) {
        if (token.length() <= 3) {
            return token;
        }
        if (token.endsWith("ing") && token.length() > 5) {
            return token.substring(0, token.length() - 3);
        }
        if (token.endsWith("ed") && token.length() > 4) {
            return token.substring(0, token.length() - 2);
        }
        if (token.endsWith("es") && token.length() > 4) {
            return token.substring(0, token.length() - 2);
        }
        if (token.endsWith("s") && token.length() > 3) {
            return token.substring(0, token.length() - 1);
        }
        return token;
    }
}
