package com.capstone.fakenews.model;

public record SearchResult(
        String title,
        String snippet,
        String url
) {
    public String combinedText() {
        return (title == null ? "" : title) + " " + (snippet == null ? "" : snippet);
    }
}
