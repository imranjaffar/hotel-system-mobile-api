package com.aurelia.hotel.repository;

import com.aurelia.hotel.persistence.LegacySnapshotEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface LegacySnapshotRepository
        extends JpaRepository<LegacySnapshotEntity, Long> {

    Optional<LegacySnapshotEntity> findByLegacyKey(String legacyKey);
}