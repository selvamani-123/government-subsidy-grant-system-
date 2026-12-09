package com.subsidy.platform.verification.repository;

import com.subsidy.platform.verification.entity.VerificationReport;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface VerificationReportRepository extends JpaRepository<VerificationReport, Long> {

    Optional<VerificationReport> findFirstByApplicationIdOrderBySubmittedAtDesc(Long applicationId);
}