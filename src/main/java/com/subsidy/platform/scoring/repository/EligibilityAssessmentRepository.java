package com.subsidy.platform.scoring.repository;

import com.subsidy.platform.scoring.entity.EligibilityAssessment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EligibilityAssessmentRepository extends JpaRepository<EligibilityAssessment, Long> {

    Optional<EligibilityAssessment> findFirstByApplicationIdOrderByAssessedAtDesc(Long applicationId);
}