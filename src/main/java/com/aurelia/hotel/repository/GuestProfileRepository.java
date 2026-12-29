package com.aurelia.hotel.repository;

import com.aurelia.hotel.persistence.GuestProfileEntity;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface GuestProfileRepository
        extends JpaRepository<GuestProfileEntity, Long> {

    Optional<GuestProfileEntity> findByGuestKey(
            String guestKey
    );

    Optional<GuestProfileEntity> findByIdentityKey(
            String identityKey
    );

    @Query("""
        SELECT g
        FROM GuestProfileEntity g
        WHERE (
            :search = ''
            OR LOWER(
                CONCAT(
                    COALESCE(g.guestName, ''),
                    ' ',
                    COALESCE(g.guestPhone, ''),
                    ' ',
                    COALESCE(g.guestEmail, ''),
                    ' ',
                    COALESCE(g.loyaltyTier, '')
                )
            ) LIKE LOWER(CONCAT('%', :search, '%'))
        )
        ORDER BY LOWER(g.guestName)
        """)
    Page<GuestProfileEntity> search(
            @Param("search") String search,
            Pageable pageable
    );
}