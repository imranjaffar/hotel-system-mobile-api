package com.aurelia.hotel.persistence;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
        name = "maintenance_tickets",
        indexes = {
                @Index(
                        name = "idx_maintenance_ticket_status",
                        columnList = "status"
                )
        }
)
public class MaintenanceTicketEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(
            name = "ticket_key",
            nullable = false,
            unique = true,
            updatable = false
    )
    private String ticketKey;

    private String roomNumber;

    @Column(name = "asset_id")
    private Long assetId;

    private String assetName;
    private String title;

    @Column(columnDefinition = "text")
    private String description;

    private String priority;
    private String status;
    private String assignedTo;

    private Instant openedAt;
    private Instant completedAt;

    public MaintenanceTicketEntity() {
    }

    public MaintenanceTicketEntity(
            String ticketKey,
            String roomNumber,
            Long assetId,
            String assetName,
            String title,
            String description,
            String priority,
            String status,
            String assignedTo,
            Instant openedAt,
            Instant completedAt) {

        this.ticketKey = ticketKey;
        this.roomNumber = roomNumber;
        this.assetId = assetId;
        this.assetName = assetName;
        this.title = title;
        this.description = description;
        this.priority = priority;
        this.status = status;
        this.assignedTo = assignedTo;
        this.openedAt = openedAt;
        this.completedAt = completedAt;
    }

    public MaintenanceTicketEntity(
            String roomNumber,
            Long assetId,
            String assetName,
            String title,
            String description,
            String priority,
            String status,
            String assignedTo,
            Instant openedAt,
            Instant completedAt) {

        this(null, roomNumber, assetId, assetName, title, description,
                priority, status, assignedTo, openedAt, completedAt);
    }

    public Long getId() { return id; }
    public String getTicketKey() { return ticketKey; }
    public String getRoomNumber() { return roomNumber; }
    public Long getAssetId() { return assetId; }
    public String getAssetName() { return assetName; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getPriority() { return priority; }
    public String getStatus() { return status; }
    public String getAssignedTo() { return assignedTo; }
    public Instant getOpenedAt() { return openedAt; }
    public Instant getCompletedAt() { return completedAt; }

    public void setTicketKey(String ticketKey) { this.ticketKey = ticketKey; }
    public void setRoomNumber(String roomNumber) { this.roomNumber = roomNumber; }
    public void setAssetId(Long assetId) { this.assetId = assetId; }
    public void setAssetName(String assetName) { this.assetName = assetName; }
    public void setTitle(String title) { this.title = title; }
    public void setDescription(String description) { this.description = description; }
    public void setPriority(String priority) { this.priority = priority; }
    public void setStatus(String status) { this.status = status; }
    public void setAssignedTo(String assignedTo) { this.assignedTo = assignedTo; }
    public void setOpenedAt(Instant openedAt) { this.openedAt = openedAt; }
    public void setCompletedAt(Instant completedAt) { this.completedAt = completedAt; }
}