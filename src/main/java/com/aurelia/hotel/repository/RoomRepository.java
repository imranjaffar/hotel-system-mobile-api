package com.aurelia.hotel.repository;

import com.aurelia.hotel.persistence.RoomEntity;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RoomRepository
        extends JpaRepository<RoomEntity, Long> {

    Optional<RoomEntity> findByNumber(String number);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT r
        FROM RoomEntity r
        WHERE r.number = :number
        """)
    Optional<RoomEntity> findForUpdateByNumber(
            @Param("number") String number
    );

    List<RoomEntity> findByStatus(String status);

    List<RoomEntity> findByHousekeeping(String housekeeping);

    @Query("""
        SELECT COUNT(r)
        FROM RoomEntity r
        WHERE LOWER(r.housekeeping) = LOWER(:housekeeping)
           OR LOWER(r.status) = LOWER(:status)
        """)
    long countDirtyOrTurnover(
            @Param("housekeeping") String housekeeping,
            @Param("status") String status
    );

    List<RoomEntity> findByTier(String tier);

    @Query("""
        SELECT r
        FROM RoomEntity r
        WHERE (
            :search = ''
            OR LOWER(
                CONCAT(
                    COALESCE(r.number, ''),
                    ' ',
                    COALESCE(r.tier, ''),
                    ' ',
                    COALESCE(r.wing, '')
                )
            ) LIKE LOWER(CONCAT('%', :search, '%'))
        )
        AND (
            :status = ''
            OR LOWER(r.status) = :status
        )
        ORDER BY r.number
        """)
    Page<RoomEntity> search(
            @Param("search") String search,
            @Param("status") String status,
            Pageable pageable
    );
}