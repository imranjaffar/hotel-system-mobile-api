package com.aurelia.hotel.repository;

import com.aurelia.hotel.persistence.NightAuditEntity;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NightAuditRepository
        extends JpaRepository<NightAuditEntity, Long> {

    boolean existsByAuditKey(String auditKey);

    @Query("""
        SELECT n
        FROM NightAuditEntity n
        WHERE (
            :search = ''
            OR LOWER(
                CONCAT(
                    COALESCE(n.runBy, ''),
                    ' ',
                    COALESCE(CAST(n.businessDate AS string), '')
                )
            ) LIKE LOWER(CONCAT('%', :search, '%'))
        )
        ORDER BY n.runAt DESC
        """)
    Page<NightAuditEntity> search(
            @Param("search") String search,
            Pageable pageable
    );
}