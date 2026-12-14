package com.aurelia.hotel.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReservationRepository
        extends JpaRepository<ReservationEntity, String> {

    List<ReservationEntity> findByStage(String stage);

    List<ReservationEntity> findByCheckedOutFalse();

    List<ReservationEntity> findByRoomNumber(String roomNumber);
}