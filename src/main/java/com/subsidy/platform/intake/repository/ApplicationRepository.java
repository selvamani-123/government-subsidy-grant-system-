package com.subsidy.platform.intake.repository;

import com.subsidy.platform.intake.entity.Application;
import com.subsidy.platform.intake.entity.ApplicationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApplicationRepository extends JpaRepository<Application, Long> {

    boolean existsByBeneficiaryIdAndSchemeIdAndStatusNot(
            Long beneficiaryId, Long schemeId, ApplicationStatus status);
}