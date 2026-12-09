package com.subsidy.platform.intake.repository;

import com.subsidy.platform.intake.entity.WorkflowHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WorkflowHistoryRepository extends JpaRepository<WorkflowHistory, Long> {

    List<WorkflowHistory> findByApplicationIdOrderByChangedAtAscIdAsc(Long applicationId);
}