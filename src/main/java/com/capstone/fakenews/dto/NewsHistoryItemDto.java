package com.capstone.fakenews.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;

public record NewsHistoryItemDto(
        Long id,
        @JsonProperty("news_text")
        String newsText,
        String verdict,
        double confidence,
        @JsonProperty("probability_real")
        Double probabilityReal,
        @JsonProperty("claimed_source_url")
        String claimedSourceUrl,
        @JsonProperty("created_at")
        Instant createdAt,
        @JsonProperty("result_json")
        String resultJson
) {
}
