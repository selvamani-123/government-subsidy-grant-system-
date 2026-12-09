package com.subsidy.platform.review.repository;

import com.subsidy.platform.review.entity.ApprovalAction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ApprovalActionRepository extends JpaRepository<ApprovalAction, Long> {

    List<ApprovalAction> findByApplicationIdOrderByDecidedAtAscIdAsc(Long applicationId);
}