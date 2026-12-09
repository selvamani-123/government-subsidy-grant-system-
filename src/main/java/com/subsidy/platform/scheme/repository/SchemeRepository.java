package com.subsidy.platform.scheme.repository;

import com.subsidy.platform.scheme.entity.Scheme;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SchemeRepository extends JpaRepository<Scheme, Long> {

    boolean existsByCode(String code);
}