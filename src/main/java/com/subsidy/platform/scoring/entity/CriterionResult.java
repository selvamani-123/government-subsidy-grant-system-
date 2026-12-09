package com.subsidy.platform.scoring.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "criterion_result")
public class CriterionResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "assessment_id", nullable = false, updatable = false)
    private Long assessmentId;

    @Column(name = "criterion_id", nullable = false, updatable = false)
    private Long criterionId;

    @Column(name = "criterion_name", nullable = false, length = 100, updatable = false)
    private String criterionName;

    @Column(name = "criterion_type", nullable = false, length = 10, updatable = false)
    private String criterionType;

    @Column(updatable = false)
    private Boolean passed;

    @Column(name = "points_earned", precision = 5, scale = 2, updatable = false)
    private BigDecimal pointsEarned;

    @Column(name = "max_points", updatable = false)
    private Integer maxPoints;

    @Column(length = 255, updatable = false)
    private String detail;

    protected CriterionResult() {
    }

    public CriterionResult(Long assessmentId, Long criterionId, String criterionName,
                           String criterionType, Boolean passed, BigDecimal pointsEarned,
                           Integer maxPoints, String detail) {
        this.assessmentId = assessmentId;
        this.criterionId = criterionId;
        this.criterionName = criterionName;
        this.criterionType = criterionType;
        this.passed = passed;
        this.pointsEarned = pointsEarned;
        this.maxPoints = maxPoints;
        this.detail = detail;
    }

    public Long getId() { return id; }
    public Long getAssessmentId() { return assessmentId; }
    public Long getCriterionId() { return criterionId; }
    public String getCriterionName() { return criterionName; }
    public String getCriterionType() { return criterionType; }
    public Boolean getPassed() { return passed; }
    public BigDecimal getPointsEarned() { return pointsEarned; }
    public Integer getMaxPoints() { return maxPoints; }
    public String getDetail() { return detail; }
}