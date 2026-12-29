package com.aurelia.hotel.repository;

import com.aurelia.hotel.persistence.AuditBaselineEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AuditBaselineRepository
        extends JpaRepository<AuditBaselineEntity, Long> {

    Optional<AuditBaselineEntity> findByBaselineKey(String baselineKey);
}