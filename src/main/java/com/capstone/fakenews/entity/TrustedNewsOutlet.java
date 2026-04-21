package com.capstone.fakenews.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "trusted_news_outlets")
public class TrustedNewsOutlet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Hostname only, lowercase, no www (e.g. bbc.com, aajtak.in).
     */
    @Column(nullable = false, unique = true, length = 255)
    private String domain;

    @Column(name = "display_name", nullable = false, length = 255)
    private String displayName;

    @Column(name = "sort_order")
    private int sortOrder;

    public TrustedNewsOutlet() {
    }

    public TrustedNewsOutlet(String domain, String displayName, int sortOrder) {
        this.domain = domain;
        this.displayName = displayName;
        this.sortOrder = sortOrder;
    }

    public Long getId() {
        return id;
    }

    public String getDomain() {
        return domain;
    }

    public void setDomain(String domain) {
        this.domain = domain;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(int sortOrder) {
        this.sortOrder = sortOrder;
    }
}
