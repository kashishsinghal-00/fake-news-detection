package com.capstone.fakenews.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * verdict: internal coarse label (ABSOLUTE_TRUE, …).
 * status: user-facing tri-state per spec — Likely Real / Possibly Fake / Uncertain.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record NewsCheckResponse(
        String verdict,
        String status,
        String detail,
        @JsonProperty("resolved_language")
        String resolvedLanguage,
        double confidence,
        @JsonProperty("probability_real")
        double probabilityReal,
        @JsonProperty("trusted_source_count")
        int trustedSourceCount,
        @JsonProperty("unknown_source_count")
        int unknownSourceCount,
        @JsonProperty("low_trust_source_count")
        int lowTrustSourceCount,
        @JsonProperty("extracted_date")
        String extractedDate,
        @JsonProperty("date_analysis_note")
        String dateAnalysisNote,
        @JsonProperty("date_event_verified")
        Boolean dateEventVerified,
        @JsonProperty("date_event_note")
        String dateEventNote,
        @JsonProperty("claimed_source_analysis")
        String claimedSourceAnalysis,
        @JsonProperty("provided_sources_summary")
        String providedSourcesSummary,
        @JsonProperty("conflict_detected")
        boolean conflictDetected,
        @JsonProperty("conflict_summary")
        String conflictSummary,
        @JsonProperty("max_cosine_similarity")
        double maxCosineSimilarity,
        @JsonProperty("matched_sources")
        List<MatchedSourceDto> matchedSources
) {
    public NewsCheckResponse {
        resolvedLanguage = (resolvedLanguage == null || resolvedLanguage.isBlank()) ? "en" : resolvedLanguage;
        if (detail == null) {
            detail = "";
        }
        if (dateEventNote == null) {
            dateEventNote = "";
        }
        if (providedSourcesSummary == null) {
            providedSourcesSummary = "";
        }
        if (conflictSummary == null) {
            conflictSummary = "";
        }
    }
}
