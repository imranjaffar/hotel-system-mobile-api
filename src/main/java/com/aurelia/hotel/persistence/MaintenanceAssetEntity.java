package com.aurelia.hotel.persistence;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "maintenance_assets")
public class MaintenanceAssetEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private String category;
    private String roomNumber;
    private String status;

    @Column(columnDefinition = "text")
    private String notes;

    private Instant createdAt;
    private Instant updatedAt;

    protected MaintenanceAssetEntity() {
    }

    public MaintenanceAssetEntity(
            String name,
            String category,
            String roomNumber,
            String status,
            String notes,
            Instant createdAt,
            Instant updatedAt) {

        this.name = name;
        this.category = category;
        this.roomNumber = roomNumber;
        this.status = status;
        this.notes = notes;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public String getRoomNumber() { return roomNumber; }
    public String getStatus() { return status; }
    public String getNotes() { return notes; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}