package com.subsidy.platform.scheme.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "scheme")
public class Scheme {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String code;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(length = 500)
    private String description;

    @Column(name = "current_version", nullable = false)
    private int currentVersion = 1;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SchemeStatus status = SchemeStatus.DRAFT;

    @Column(name = "total_budget", nullable = false)
    private BigDecimal totalBudget;

    @Column(name = "min_grant_amount", nullable = false)
    private BigDecimal minGrantAmount;

    @Column(name = "max_grant_amount", nullable = false)
    private BigDecimal maxGrantAmount;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Scheme() {
    }

    public Scheme(String code, String name, String description, BigDecimal totalBudget,
                  BigDecimal minGrantAmount, BigDecimal maxGrantAmount,
                  LocalDate startDate, LocalDate endDate) {
        this.code = code;
        this.name = name;
        this.description = description;
        this.totalBudget = totalBudget;
        this.minGrantAmount = minGrantAmount;
        this.maxGrantAmount = maxGrantAmount;
        this.startDate = startDate;
        this.endDate = endDate;
    }

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public int getCurrentVersion() { return currentVersion; }
    public SchemeStatus getStatus() { return status; }
    public BigDecimal getTotalBudget() { return totalBudget; }
    public BigDecimal getMinGrantAmount() { return minGrantAmount; }
    public BigDecimal getMaxGrantAmount() { return maxGrantAmount; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public Instant getCreatedAt() { return createdAt; }
}