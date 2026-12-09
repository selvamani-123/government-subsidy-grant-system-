package com.subsidy.platform.review.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "approval_action")
public class ApprovalAction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "application_id", nullable = false, updatable = false)
    private Long applicationId;

    @Column(name = "officer_id", updatable = false)
    private Long officerId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10, updatable = false)
    private ApprovalStage stage;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10, updatable = false)
    private ReviewDecision decision;

    @Column(nullable = false, length = 500, updatable = false)
    private String comment;

    @Column(name = "decided_at", nullable = false, updatable = false)
    private Instant decidedAt;

    protected ApprovalAction() {
    }

    public ApprovalAction(Long applicationId, Long officerId, ApprovalStage stage,
                          ReviewDecision decision, String comment) {
        this.applicationId = applicationId;
        this.officerId = officerId;
        this.stage = stage;
        this.decision = decision;
        this.comment = comment;
        this.decidedAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getApplicationId() { return applicationId; }
    public Long getOfficerId() { return officerId; }
    public ApprovalStage getStage() { return stage; }
    public ReviewDecision getDecision() { return decision; }
    public String getComment() { return comment; }
    public Instant getDecidedAt() { return decidedAt; }
}