package com.aurelia.hotel.repository;

import com.aurelia.hotel.persistence.PropertySettingsEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PropertySettingsRepository
        extends JpaRepository<PropertySettingsEntity, Long> {

    Optional<PropertySettingsEntity> findByPropertyKey(String propertyKey);
}