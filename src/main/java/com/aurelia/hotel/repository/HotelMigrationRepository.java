package com.aurelia.hotel.repository;

import com.aurelia.hotel.persistence.HotelMigrationEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HotelMigrationRepository
        extends JpaRepository<HotelMigrationEntity, Long> {

    boolean existsByMigrationId(String migrationId);
}