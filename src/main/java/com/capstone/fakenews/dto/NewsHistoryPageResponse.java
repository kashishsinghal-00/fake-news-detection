package com.capstone.fakenews.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record NewsHistoryPageResponse(
        List<NewsHistoryItemDto> content,
        int page,
        int size,
        @JsonProperty("total_elements")
        long totalElements,
        @JsonProperty("total_pages")
        int totalPages,
        boolean last
) {
}
