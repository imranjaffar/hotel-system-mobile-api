package com.aurelia.hotel.repository;

import com.aurelia.hotel.persistence.FolioItemEntity;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface FolioItemRepository
        extends JpaRepository<FolioItemEntity, Long> {

    List<FolioItemEntity> findByReservationIdOrderByCreatedAtAsc(
            String reservationId
    );

    boolean existsByFolioKey(String folioKey);

    long countByReservationId(String reservationId);

    @Query("""
        SELECT COALESCE(SUM(f.amountInr), 0)
        FROM FolioItemEntity f
        WHERE f.reservationId IN :reservationIds
          AND f.amountInr > 0
        """)
    BigDecimal sumPositiveAmountsByReservationIds(
            @Param("reservationIds") List<String> reservationIds
    );

    @Query("""
        SELECT COALESCE(SUM(f.amountInr), 0)
        FROM FolioItemEntity f
        WHERE f.reservationId IN (
            SELECT r.reservationKey
            FROM ReservationEntity r
            WHERE LOWER(r.stage) = 'checked-in'
        )
        """)
    BigDecimal sumInHouseBalances();

    @Query("""
        SELECT f
        FROM FolioItemEntity f
        WHERE (
            :search = ''
            OR LOWER(
                CONCAT(
                    COALESCE(f.reservationId, ''),
                    ' ',
                    COALESCE(f.category, ''),
                    ' ',
                    COALESCE(f.description, '')
                )
            ) LIKE LOWER(CONCAT('%', :search, '%'))
        )
        ORDER BY f.createdAt DESC
        """)
    Page<FolioItemEntity> search(
            @Param("search") String search,
            Pageable pageable
    );
}