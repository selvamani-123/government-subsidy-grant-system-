package com.subsidy.platform.gis.dto;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * DTO representing geospatial, demographic, and budgetary telemetry
 * for a Maharashtra administrative district.
 * Lead Author: Yash Shrimali (Group 2 Lead System Architect & Sole Developer)
 */
public class DistrictGisTelemetryDto {
    private String districtCode;
    private String districtName;
    private String division;
    private String headquarters;
    private double latitude;
    private double longitude;
    private BigDecimal allocatedBudgetInr;
    private BigDecimal disbursedBudgetInr;
    private BigDecimal committedBudgetInr;
    private double utilizationPercentage;
    private int beneficiaryCount;
    private int activeSchemesCount;
    private double agrarianDistressMultiplier; // 1.0 (Normal) to 1.35 (Severe Agrarian Stress/Drought)
    private int fieldAuditsCompleted;
    private int fieldAuditsPending;
    private Instant lastUpdated;

    public DistrictGisTelemetryDto() {}

    public DistrictGisTelemetryDto(String districtCode, String districtName, String division,
                                   String headquarters, double latitude, double longitude,
                                   BigDecimal allocatedBudgetInr, BigDecimal disbursedBudgetInr,
                                   BigDecimal committedBudgetInr, double utilizationPercentage,
                                   int beneficiaryCount, int activeSchemesCount,
                                   double agrarianDistressMultiplier, int fieldAuditsCompleted,
                                   int fieldAuditsPending, Instant lastUpdated) {
        this.districtCode = districtCode;
        this.districtName = districtName;
        this.division = division;
        this.headquarters = headquarters;
        this.latitude = latitude;
        this.longitude = longitude;
        this.allocatedBudgetInr = allocatedBudgetInr;
        this.disbursedBudgetInr = disbursedBudgetInr;
        this.committedBudgetInr = committedBudgetInr;
        this.utilizationPercentage = utilizationPercentage;
        this.beneficiaryCount = beneficiaryCount;
        this.activeSchemesCount = activeSchemesCount;
        this.agrarianDistressMultiplier = agrarianDistressMultiplier;
        this.fieldAuditsCompleted = fieldAuditsCompleted;
        this.fieldAuditsPending = fieldAuditsPending;
        this.lastUpdated = lastUpdated;
    }

    public String getDistrictCode() { return districtCode; }
    public void setDistrictCode(String districtCode) { this.districtCode = districtCode; }

    public String getDistrictName() { return districtName; }
    public void setDistrictName(String districtName) { this.districtName = districtName; }

    public String getDivision() { return division; }
    public void setDivision(String division) { this.division = division; }

    public String getHeadquarters() { return headquarters; }
    public void setHeadquarters(String headquarters) { this.headquarters = headquarters; }

    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }

    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }

    public BigDecimal getAllocatedBudgetInr() { return allocatedBudgetInr; }
    public void setAllocatedBudgetInr(BigDecimal allocatedBudgetInr) { this.allocatedBudgetInr = allocatedBudgetInr; }

    public BigDecimal getDisbursedBudgetInr() { return disbursedBudgetInr; }
    public void setDisbursedBudgetInr(BigDecimal disbursedBudgetInr) { this.disbursedBudgetInr = disbursedBudgetInr; }

    public BigDecimal getCommittedBudgetInr() { return committedBudgetInr; }
    public void setCommittedBudgetInr(BigDecimal committedBudgetInr) { this.committedBudgetInr = committedBudgetInr; }

    public double getUtilizationPercentage() { return utilizationPercentage; }
    public void setUtilizationPercentage(double utilizationPercentage) { this.utilizationPercentage = utilizationPercentage; }

    public int getBeneficiaryCount() { return beneficiaryCount; }
    public void setBeneficiaryCount(int beneficiaryCount) { this.beneficiaryCount = beneficiaryCount; }

    public int getActiveSchemesCount() { return activeSchemesCount; }
    public void setActiveSchemesCount(int activeSchemesCount) { this.activeSchemesCount = activeSchemesCount; }

    public double getAgrarianDistressMultiplier() { return agrarianDistressMultiplier; }
    public void setAgrarianDistressMultiplier(double agrarianDistressMultiplier) { this.agrarianDistressMultiplier = agrarianDistressMultiplier; }

    public int getFieldAuditsCompleted() { return fieldAuditsCompleted; }
    public void setFieldAuditsCompleted(int fieldAuditsCompleted) { this.fieldAuditsCompleted = fieldAuditsCompleted; }

    public int getFieldAuditsPending() { return fieldAuditsPending; }
    public void setFieldAuditsPending(int fieldAuditsPending) { this.fieldAuditsPending = fieldAuditsPending; }

    public Instant getLastUpdated() { return lastUpdated; }
    public void setLastUpdated(Instant lastUpdated) { this.lastUpdated = lastUpdated; }
}
