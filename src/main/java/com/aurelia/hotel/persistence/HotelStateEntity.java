package com.aurelia.hotel.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "hotel_state")
public class HotelStateEntity {

    @Id
    private String id;

    @Column(columnDefinition = "text", nullable = false)
    private String payload;

    protected HotelStateEntity() {}

    public HotelStateEntity(String id, String payload) {
        this.id = id;
        this.payload = payload;
    }

    public String getPayload() {
        return payload;
    }
}
