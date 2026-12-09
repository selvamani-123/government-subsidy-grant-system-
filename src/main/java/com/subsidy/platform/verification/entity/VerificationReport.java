package com.subsidy.platform.verification.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "verification_report")
public class VerificationReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "task_id", nullable = false, updatable = false)
    private Long taskId;

    @Column(name = "application_id", nullable = false, updatable = false)
    private Long applicationId;

    @Column(name = "officer_id", updatable = false)
    private Long officerId;

    @Column(name = "gps_latitude", nullable = false, precision = 9, scale = 6, updatable = false)
    private BigDecimal gpsLatitude;

    @Column(name = "gps_longitude", nullable = false, precision = 9, scale = 6, updatable = false)
    private BigDecimal gpsLongitude;

    @Column(name = "verified_land_acres", precision = 8, scale = 2, updatable = false)
    private BigDecimal verifiedLandAcres;

    @Column(nullable = false, length = 1000, updatable = false)
    private String findings;

    @Column(name = "contradicts_claim", nullable = false, updatable = false)
    private boolean contradictsClaim;

    @Column(name = "submitted_at", nullable = false, updatable = false)
    private Instant submittedAt;

    protected VerificationReport() {
    }

    public VerificationReport(Long taskId, Long applicationId, Long officerId,
                              BigDecimal gpsLatitude, BigDecimal gpsLongitude,
                              BigDecimal verifiedLandAcres, String findings,
                              boolean contradictsClaim) {
        this.taskId = taskId;
        this.applicationId = applicationId;
        this.officerId = officerId;
        this.gpsLatitude = gpsLatitude;
        this.gpsLongitude = gpsLongitude;
        this.verifiedLandAcres = verifiedLandAcres;
        this.findings = findings;
        this.contradictsClaim = contradictsClaim;
        this.submittedAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getTaskId() { return taskId; }
    public Long getApplicationId() { return applicationId; }
    public Long getOfficerId() { return officerId; }
    public BigDecimal getGpsLatitude() { return gpsLatitude; }
    public BigDecimal getGpsLongitude() { return gpsLongitude; }
    public BigDecimal getVerifiedLandAcres() { return verifiedLandAcres; }
    public String getFindings() { return findings; }
    public boolean isContradictsClaim() { return contradictsClaim; }
    public Instant getSubmittedAt() { return submittedAt; }
}