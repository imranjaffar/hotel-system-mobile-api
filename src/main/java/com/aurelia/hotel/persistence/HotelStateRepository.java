package com.aurelia.hotel.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

public interface HotelStateRepository extends JpaRepository<HotelStateEntity, String> {}
