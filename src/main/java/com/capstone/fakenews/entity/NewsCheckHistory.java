package com.capstone.fakenews.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "news_check_history")
public class NewsCheckHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "news_text", columnDefinition = "TEXT", nullable = false)
    private String newsText;

    @Column(nullable = false, length = 64)
    private String status;

    @Column(nullable = false)
    private double confidence;

    @Column(name = "probability_real")
    private Double probabilityReal;

    @Column(name = "claimed_source_url", length = 1024)
    private String claimedSourceUrl;

    @Column(name = "matched_sources_json", columnDefinition = "LONGTEXT")
    private String matchedSourcesJson;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public String getNewsText() {
        return newsText;
    }

    public void setNewsText(String newsText) {
        this.newsText = newsText;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public double getConfidence() {
        return confidence;
    }

    public void setConfidence(double confidence) {
        this.confidence = confidence;
    }

    public Double getProbabilityReal() {
        return probabilityReal;
    }

    public void setProbabilityReal(Double probabilityReal) {
        this.probabilityReal = probabilityReal;
    }

    public String getClaimedSourceUrl() {
        return claimedSourceUrl;
    }

    public void setClaimedSourceUrl(String claimedSourceUrl) {
        this.claimedSourceUrl = claimedSourceUrl;
    }

    public String getMatchedSourcesJson() {
        return matchedSourcesJson;
    }

    public void setMatchedSourcesJson(String matchedSourcesJson) {
        this.matchedSourcesJson = matchedSourcesJson;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
