package com.aurelia.hotel.repository;

import com.aurelia.hotel.persistence.BaselineRoomEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BaselineRoomRepository
        extends JpaRepository<BaselineRoomEntity, Long> {

    List<BaselineRoomEntity> findByBaselineId(String baselineId);
}