package com.aurelia.hotel.repository;

import com.aurelia.hotel.persistence.BaselineReservationEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BaselineReservationRepository
        extends JpaRepository<BaselineReservationEntity, Long> {

    List<BaselineReservationEntity> findByBaselineId(String baselineId);
}