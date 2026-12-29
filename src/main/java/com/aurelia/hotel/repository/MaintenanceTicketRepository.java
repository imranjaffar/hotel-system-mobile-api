package com.aurelia.hotel.repository;

import com.aurelia.hotel.persistence.MaintenanceTicketEntity;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface MaintenanceTicketRepository
        extends JpaRepository<MaintenanceTicketEntity, Long> {

    Optional<MaintenanceTicketEntity> findByTicketKey(String ticketKey);

    long countByStatusNotIgnoreCase(String status);

    @Query("""
        SELECT t
        FROM MaintenanceTicketEntity t
        WHERE (
            :search = ''
            OR LOWER(
                CONCAT(
                    COALESCE(t.title, ''),
                    ' ',
                    COALESCE(t.description, ''),
                    ' ',
                    COALESCE(t.roomNumber, ''),
                    ' ',
                    COALESCE(t.assetName, ''),
                    ' ',
                    COALESCE(t.assignedTo, '')
                )
            ) LIKE LOWER(CONCAT('%', :search, '%'))
        )
        AND (
            :status = ''
            OR LOWER(t.status) = :status
        )
        ORDER BY t.openedAt DESC
        """)
    Page<MaintenanceTicketEntity> search(
            @Param("search") String search,
            @Param("status") String status,
            Pageable pageable
    );
}