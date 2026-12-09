package com.subsidy.platform.intake.repository;

import com.subsidy.platform.intake.entity.Beneficiary;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BeneficiaryRepository extends JpaRepository<Beneficiary, Long> {

    boolean existsByNationalIdHash(String nationalIdHash);

    Optional<Beneficiary> findByUserId(Long userId);

    Optional<Beneficiary> findByNationalIdHash(String nationalIdHash);
}