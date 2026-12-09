package com.subsidy.platform.verification.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "verification_task")
public class VerificationTask {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "application_id", nullable = false, updatable = false)
    private Long applicationId;

    @Column(name = "district_id", nullable = false, updatable = false)
    private Long districtId;

    @Column(name = "officer_id")
    private Long officerId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10, updatable = false)
    private TaskPriority priority;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TaskStatus status;

    @Column(name = "due_date", nullable = false, updatable = false)
    private LocalDate dueDate;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    protected VerificationTask() {
    }

    public VerificationTask(Long applicationId, Long districtId, TaskPriority priority, LocalDate dueDate) {
        this.applicationId = applicationId;
        this.districtId = districtId;
        this.priority = priority;
        this.dueDate = dueDate;
        this.status = TaskStatus.PENDING;
        this.createdAt = Instant.now();
    }

    public void markCompleted(Long officerId) {
        this.status = TaskStatus.COMPLETED;
        this.officerId = officerId;
        this.completedAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getApplicationId() { return applicationId; }
    public Long getDistrictId() { return districtId; }
    public Long getOfficerId() { return officerId; }
    public TaskPriority getPriority() { return priority; }
    public TaskStatus getStatus() { return status; }
    public LocalDate getDueDate() { return dueDate; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getCompletedAt() { return completedAt; }
}