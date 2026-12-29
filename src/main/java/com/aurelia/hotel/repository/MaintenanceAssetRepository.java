package com.aurelia.hotel.repository;

import com.aurelia.hotel.persistence.MaintenanceAssetEntity;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface MaintenanceAssetRepository
        extends JpaRepository<MaintenanceAssetEntity, Long> {

    Optional<MaintenanceAssetEntity> findByAssetKey(String assetKey);

    @Query("""
        SELECT a
        FROM MaintenanceAssetEntity a
        WHERE (
            :search = ''
            OR LOWER(
                CONCAT(
                    COALESCE(a.name, ''),
                    ' ',
                    COALESCE(a.category, ''),
                    ' ',
                    COALESCE(a.roomNumber, ''),
                    ' ',
                    COALESCE(a.notes, '')
                )
            ) LIKE LOWER(CONCAT('%', :search, '%'))
        )
        AND (
            :status = ''
            OR LOWER(a.status) = :status
        )
        ORDER BY a.name
        """)
    Page<MaintenanceAssetEntity> search(
            @Param("search") String search,
            @Param("status") String status,
            Pageable pageable
    );
}