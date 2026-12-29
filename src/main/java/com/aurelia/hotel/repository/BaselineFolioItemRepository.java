package com.aurelia.hotel.repository;

import com.aurelia.hotel.persistence.BaselineFolioItemEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BaselineFolioItemRepository
        extends JpaRepository<BaselineFolioItemEntity, Long> {

    List<BaselineFolioItemEntity> findByBaselineId(String baselineId);
}