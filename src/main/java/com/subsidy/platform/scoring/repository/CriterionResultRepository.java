package com.subsidy.platform.scoring.repository;

import com.subsidy.platform.scoring.entity.CriterionResult;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CriterionResultRepository extends JpaRepository<CriterionResult, Long> {

    List<CriterionResult> findByAssessmentIdOrderById(Long assessmentId);
}