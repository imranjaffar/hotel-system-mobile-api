package com.aurelia.hotel.repository;

import com.aurelia.hotel.persistence.AuditLogEntity;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuditLogRepository
        extends JpaRepository<AuditLogEntity, Long> {

    boolean existsByAuditKey(String auditKey);

    @Query("""
        SELECT a
        FROM AuditLogEntity a
        WHERE (
            :search = ''
            OR LOWER(
                CONCAT(
                    COALESCE(a.actor, ''),
                    ' ',
                    COALESCE(a.action, ''),
                    ' ',
                    COALESCE(a.summary, ''),
                    ' ',
                    COALESCE(a.entityId, '')
                )
            ) LIKE LOWER(CONCAT('%', :search, '%'))
        )
        AND (
            :category = ''
            OR LOWER(a.category) = :category
        )
        ORDER BY a.timestamp DESC
        """)
    Page<AuditLogEntity> search(
            @Param("search") String search,
            @Param("category") String category,
            Pageable pageable
    );
}
