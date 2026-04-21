package com.capstone.fakenews.service;

import com.capstone.fakenews.util.TrustedSourceRegistry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

@Service
public class SourceCredibilityService {

    private final TrustedSourceRegistry trustedSourceRegistry;
    private final Set<String> lowTrustDomains;

    public SourceCredibilityService(
            TrustedSourceRegistry trustedSourceRegistry,
            @Value("${app.low-trust-domains}") String lowTrustCsv
    ) {
        this.trustedSourceRegistry = trustedSourceRegistry;
        this.lowTrustDomains = parseDomains(lowTrustCsv);
    }

    public String classify(String url) {
        String host = extractHost(url);
        if (host == null || host.isBlank()) {
            return "UNKNOWN";
        }
        if (trustedSourceRegistry.isTrusted(url)) {
            return "TRUSTED";
        }
        String normalized = normalizeHost(host);
        if (lowTrustDomains.contains(normalized)) {
            return "LOW_TRUST";
        }
        return "UNKNOWN";
    }

    /**
     * Spec-aligned tiers: trusted = high, generic web = medium, social/wiki = low.
     */
    public String tier(String url) {
        return switch (classify(url)) {
            case "TRUSTED" -> "HIGH";
            case "LOW_TRUST" -> "LOW";
            default -> "MEDIUM";
        };
    }

    /**
     * Numeric credibility weight in [0, 1] for aggregation (no external APIs).
     */
    public double credibilityScore(String url) {
        return switch (classify(url)) {
            case "TRUSTED" -> 1.0;
            case "LOW_TRUST" -> 0.25;
            default -> 0.55;
        };
    }

    public String extractHostDisplay(String url) {
        String host = extractHost(url);
        if (host == null) {
            return "";
        }
        return host.startsWith("www.") ? host.substring(4) : host;
    }

    private String extractHost(String url) {
        try {
            String u = url;
            if (!u.startsWith("http://") && !u.startsWith("https://")) {
                u = "https://" + u;
            }
            String host = URI.create(u).getHost();
            return host == null ? null : host.toLowerCase(Locale.ROOT);
        } catch (Exception ex) {
            return null;
        }
    }

    private String normalizeHost(String host) {
        String h = host.toLowerCase(Locale.ROOT);
        if (h.startsWith("www.")) {
            return h.substring(4);
        }
        return h;
    }

    private Set<String> parseDomains(String csv) {
        Set<String> set = new HashSet<>();
        if (csv == null || csv.isBlank()) {
            return set;
        }
        for (String part : csv.split(",")) {
            String d = part.trim().toLowerCase(Locale.ROOT);
            if (!d.isEmpty()) {
                set.add(d);
            }
        }
        return set;
    }
}
