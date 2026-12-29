package com.aurelia.hotel.persistence;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "maintenance_assets")
public class MaintenanceAssetEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(
            name = "asset_key",
            nullable = false,
            unique = true,
            updatable = false
    )
    private String assetKey;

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
    public String getAssetKey() { return assetKey; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public String getRoomNumber() { return roomNumber; }
    public String getStatus() { return status; }
    public String getNotes() { return notes; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void setAssetKey(String assetKey) { this.assetKey = assetKey; }
    public void setName(String name) { this.name = name; }
    public void setCategory(String category) { this.category = category; }
    public void setRoomNumber(String roomNumber) { this.roomNumber = roomNumber; }
    public void setStatus(String status) { this.status = status; }
    public void setNotes(String notes) { this.notes = notes; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}