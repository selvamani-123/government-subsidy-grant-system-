package com.subsidy.platform.verification.repository;

import com.subsidy.platform.verification.entity.TaskStatus;
import com.subsidy.platform.verification.entity.VerificationTask;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VerificationTaskRepository extends JpaRepository<VerificationTask, Long> {

    Optional<VerificationTask> findByApplicationIdAndStatus(Long applicationId, TaskStatus status);

    List<VerificationTask> findByStatusOrderByDueDate(TaskStatus status);
}