package com.capstone.fakenews.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;

import java.util.ArrayList;
import java.util.List;

public record NewsCheckRequest(
        @NotBlank(message = "newsText must not be blank")
        String newsText,

        /**
         * Optional list of URLs the user cites (article pages). Validated for credibility and consistency.
         */
        @JsonProperty("provided_sources")
        List<String> providedSources
) {
    @JsonCreator(mode = JsonCreator.Mode.PROPERTIES)
    public NewsCheckRequest(
            @JsonProperty("newsText") String newsText,
            @JsonProperty("provided_sources") List<String> providedSources
    ) {
        this.newsText = newsText;
        if (providedSources == null) {
            this.providedSources = List.of();
        } else {
            List<String> cleaned = new ArrayList<>();
            for (String s : providedSources) {
                if (s != null && !s.isBlank()) {
                    cleaned.add(s.trim());
                }
            }
            this.providedSources = List.copyOf(cleaned);
        }
    }
}
