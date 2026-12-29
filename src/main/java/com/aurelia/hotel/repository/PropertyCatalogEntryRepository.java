package com.aurelia.hotel.repository;

import com.aurelia.hotel.persistence.PropertyCatalogEntryEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PropertyCatalogEntryRepository
        extends JpaRepository<PropertyCatalogEntryEntity, Long> {

    List<PropertyCatalogEntryEntity>
    findByOwnerIdOrderByCategoryAscSortOrderAsc(String ownerId);

    void deleteByOwnerId(String ownerId);
}