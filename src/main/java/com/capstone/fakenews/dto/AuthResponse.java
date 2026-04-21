package com.capstone.fakenews.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record AuthResponse(
        @JsonProperty("user_id")
        Long userId,
        String email,
        @JsonProperty("full_name")
        String fullName,
        @JsonProperty("access_token")
        String accessToken,
        @JsonProperty("token_type")
        String tokenType
) {
}
