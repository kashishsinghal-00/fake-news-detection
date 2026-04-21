package com.capstone.fakenews.util;

import com.capstone.fakenews.repository.TrustedNewsOutletRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Trusted domains from {@code app.trusted-domains} (YAML) plus rows in {@code trusted_news_outlets}.
 */
@Component
public class TrustedSourceRegistry {

    private final TrustedNewsOutletRepository outletRepository;
    private final String yamlCsv;
    private final Set<String> trustedDomains = ConcurrentHashMap.newKeySet();

    public TrustedSourceRegistry(
            TrustedNewsOutletRepository outletRepository,
            @Value("${app.trusted-domains}") String yamlCsv
    ) {
        this.outletRepository = outletRepository;
        this.yamlCsv = yamlCsv;
    }

    /**
     * Reload YAML + database domains. Called at startup after optional seeding.
     */
    public void reload() {
        trustedDomains.clear();
        trustedDomains.addAll(parseCsv(yamlCsv));
        outletRepository.findAll().forEach(o -> trustedDomains.add(normalizeHost(o.getDomain())));
    }

    private static Set<String> parseCsv(String csv) {
        if (csv == null || csv.isBlank()) {
            return Set.of();
        }
        return Arrays.stream(csv.split(","))
                .map(s -> normalizeHost(s.trim()))
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toSet());
    }

    private static String normalizeHost(String hostOrUrl) {
        if (hostOrUrl == null || hostOrUrl.isBlank()) {
            return "";
        }
        String s = hostOrUrl.toLowerCase(Locale.ROOT).trim();
        try {
            if (!s.startsWith("http://") && !s.startsWith("https://")) {
                s = "https://" + s;
            }
            String host = URI.create(s).getHost();
            if (host == null) {
                return "";
            }
            return host.startsWith("www.") ? host.substring(4) : host;
        } catch (Exception ex) {
            return "";
        }
    }

    public boolean isTrusted(String url) {
        try {
            String u = url;
            if (u != null && !u.startsWith("http://") && !u.startsWith("https://")) {
                u = "https://" + u;
            }
            String host = URI.create(u).getHost();
            if (host == null) {
                return false;
            }
            String normalizedHost = host.toLowerCase(Locale.ROOT);
            if (normalizedHost.startsWith("www.")) {
                normalizedHost = normalizedHost.substring(4);
            }
            final String h = normalizedHost;
            return trustedDomains.stream()
                    .anyMatch(domain -> h.equals(domain) || h.endsWith("." + domain));
        } catch (Exception ex) {
            return false;
        }
    }

    public int trustedDomainCount() {
        return trustedDomains.size();
    }
}
