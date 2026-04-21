package com.capstone.fakenews.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;

public record UserProfileDto(
        Long id,
        String email,
        @JsonProperty("full_name")
        String fullName,
        @JsonProperty("created_at")
        Instant createdAt
) {
}
