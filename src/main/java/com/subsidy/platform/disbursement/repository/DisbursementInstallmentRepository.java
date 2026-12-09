package com.subsidy.platform.disbursement.repository;

import com.subsidy.platform.disbursement.entity.DisbursementInstallment;
import com.subsidy.platform.disbursement.entity.InstallmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface DisbursementInstallmentRepository extends JpaRepository<DisbursementInstallment, Long> {

    List<DisbursementInstallment> findByApplicationIdOrderByInstallmentNoAsc(Long applicationId);

    boolean existsByApplicationId(Long applicationId);

    List<DisbursementInstallment> findByStatusAndDueDateBefore(InstallmentStatus status, LocalDate date);
}