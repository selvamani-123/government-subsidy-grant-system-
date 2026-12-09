package com.subsidy.platform.compliance.repository;

import com.subsidy.platform.compliance.entity.ComplianceSubmission;
import com.subsidy.platform.compliance.entity.SubmissionStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ComplianceSubmissionRepository extends JpaRepository<ComplianceSubmission, Long> {

    List<ComplianceSubmission> findByApplicationIdOrderBySubmittedAtAscIdAsc(Long applicationId);

    boolean existsByInstallmentIdAndStatus(Long installmentId, SubmissionStatus status);
}