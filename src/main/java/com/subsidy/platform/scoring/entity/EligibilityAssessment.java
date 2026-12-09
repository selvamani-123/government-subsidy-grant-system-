package com.subsidy.platform.scoring.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "eligibility_assessment")
public class EligibilityAssessment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "application_id", nullable = false, updatable = false)
    private Long applicationId;

    @Column(name = "scheme_version", nullable = false, updatable = false)
    private Integer schemeVersion;

    @Column(name = "knockout_passed", nullable = false, updatable = false)
    private boolean knockoutPassed;

    @Column(name = "total_score", nullable = false, precision = 5, scale = 2, updatable = false)
    private BigDecimal totalScore;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, updatable = false)
    private AssessmentRouting routing;

    @Column(name = "assessed_at", nullable = false, updatable = false)
    private Instant assessedAt;

    protected EligibilityAssessment() {
    }

    public EligibilityAssessment(Long applicationId, Integer schemeVersion, boolean knockoutPassed,
                                 BigDecimal totalScore, AssessmentRouting routing) {
        this.applicationId = applicationId;
        this.schemeVersion = schemeVersion;
        this.knockoutPassed = knockoutPassed;
        this.totalScore = totalScore;
        this.routing = routing;
        this.assessedAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getApplicationId() { return applicationId; }
    public Integer getSchemeVersion() { return schemeVersion; }
    public boolean isKnockoutPassed() { return knockoutPassed; }
    public BigDecimal getTotalScore() { return totalScore; }
    public AssessmentRouting getRouting() { return routing; }
    public Instant getAssessedAt() { return assessedAt; }
}