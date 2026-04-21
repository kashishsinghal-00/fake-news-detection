package com.capstone.fakenews.util;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class FakeProneSourceRegistry {

    private final Set<String> fakeProneDomains;

    public FakeProneSourceRegistry(@Value("${app.fake-prone-domains:}") String csv) {
        if (csv == null || csv.isBlank()) {
            this.fakeProneDomains = Set.of();
        } else {
            this.fakeProneDomains = Arrays.stream(csv.split(","))
                    .map(s -> s.toLowerCase(Locale.ROOT).trim())
                    .filter(s -> !s.isEmpty())
                    .collect(Collectors.toCollection(HashSet::new));
        }
    }

    public boolean isFakeProne(String url) {
        try {
            String u = url;
            if (!u.startsWith("http://") && !u.startsWith("https://")) {
                u = "https://" + u;
            }
            String host = URI.create(u).getHost();
            if (host == null) {
                return false;
            }
            String normalized = host.toLowerCase(Locale.ROOT);
            if (normalized.startsWith("www.")) {
                normalized = normalized.substring(4);
            }
            final String h = normalized;
            return fakeProneDomains.stream().anyMatch(d -> h.equals(d) || h.endsWith("." + d));
        } catch (Exception ex) {
            return false;
        }
    }
}
