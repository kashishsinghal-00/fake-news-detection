package com.capstone.fakenews.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record MatchedSourceDto(
        String title,
        String url,
        @JsonProperty("similarity_score")
        double similarityScore,
        @JsonProperty("cosine_tfidf")
        double cosineTfidf,
        @JsonProperty("source_credibility")
        String sourceCredibility,
        @JsonProperty("credibility_tier")
        String credibilityTier,
        @JsonProperty("credibility_score")
        double credibilityScore,
        @JsonProperty("outlet_domain")
        String outletDomain
) {
}
