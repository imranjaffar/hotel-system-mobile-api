package com.aurelia.hotel.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.List;

@Repository
public interface RoomRepository
        extends JpaRepository<RoomEntity, String> {

    Optional<RoomEntity> findByNumber(String number);

    List<RoomEntity> findByStatus(String status);

    List<RoomEntity> findByHousekeeping(String housekeeping);

    List<RoomEntity> findByTier(String tier);
}