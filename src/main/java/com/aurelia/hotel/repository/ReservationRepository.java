package com.aurelia.hotel.repository;

import com.aurelia.hotel.persistence.ReservationEntity;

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
public interface ReservationRepository
        extends JpaRepository<ReservationEntity, Long> {

    Optional<ReservationEntity> findByReservationKey(
            String reservationKey
    );

    List<ReservationEntity> findByStage(String stage);

    List<ReservationEntity> findByCheckedOutFalse();

    List<ReservationEntity> findByRoomNumber(String roomNumber);

    long countByCheckInDateAndStageNot(
            String checkInDate,
            String stage
    );

    long countByCheckOutDateAndStage(
            String checkOutDate,
            String stage
    );

    long countByStage(String stage);

    // ============================================================
    // PESSIMISTIC LOCKING
    // ============================================================

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT r
        FROM ReservationEntity r
        WHERE r.reservationKey = :reservationKey
        """)
    Optional<ReservationEntity> findForUpdateByReservationKey(
            @Param("reservationKey") String reservationKey
    );

    // ============================================================
    // GUEST VISITS
    // ============================================================

    @Query("""
        SELECT r
        FROM ReservationEntity r
        WHERE (
            :email IS NOT NULL
            AND LOWER(r.guestEmail) = :email
        )
        OR (
            :phone IS NOT NULL
            AND r.guestPhone = :phone
        )
        OR (
            :guestName IS NOT NULL
            AND LOWER(r.guestName) = :guestName
        )
        ORDER BY r.checkInDate DESC
        """)
    List<ReservationEntity> findGuestVisits(
            @Param("email") String email,
            @Param("phone") String phone,
            @Param("guestName") String guestName
    );

    // ============================================================
    // PAGINATION AND SEARCH
    // ============================================================

    @Query("""
        SELECT r
        FROM ReservationEntity r
        WHERE (
            :search = ''
            OR LOWER(
                CONCAT(
                    COALESCE(r.guestName, ''),
                    ' ',
                    COALESCE(r.confirmationCode, ''),
                    ' ',
                    COALESCE(r.roomNumber, ''),
                    ' ',
                    COALESCE(r.reservationKey, '')
                )
            ) LIKE LOWER(CONCAT('%', :search, '%'))
        )
        AND (
            :status = ''
            OR LOWER(r.stage) = :status
        )
        ORDER BY r.id
        """)
    Page<ReservationEntity> search(
            @Param("search") String search,
            @Param("status") String status,
            Pageable pageable
    );

    // ============================================================
    // DOUBLE-BOOKING PROTECTION
    // ============================================================

    @Query("""
    SELECT COUNT(r)
    FROM ReservationEntity r
    WHERE r.roomNumber = :roomNumber
      AND (
          :excludeReservationKey IS NULL
          OR r.reservationKey <> :excludeReservationKey
      )
      AND LOWER(r.stage) NOT IN (
          'cancelled',
          'no-show',
          'checked-out'
      )
      AND r.checkInDate < :checkOutDate
      AND r.checkOutDate > :checkInDate
    """)
    long countOverlappingReservations(
            @Param("roomNumber") String roomNumber,
            @Param("checkInDate") String checkInDate,
            @Param("checkOutDate") String checkOutDate,
            @Param("excludeReservationKey") String excludeReservationKey
    );
}