package com.aurelia.hotel.persistence;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "audit_baseline_rooms")
public class BaselineRoomEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String baselineId;
    private String roomNumber;
    private int floor;
    private String wing;
    private String tier;

    private BigDecimal nightlyRateInr;
    private Integer gstRateOverridePct;

    private int maxGuests;
    private int sqm;

    private String status;
    private String housekeeping;
    private String assignedAttendant;
    private String currentReservationId;
    private String image;
    private Instant lastUpdated;

    @ElementCollection
    @org.hibernate.annotations.BatchSize(size = 50)
    @CollectionTable(
            name = "audit_baseline_room_amenities",
            joinColumns = @JoinColumn(name = "baseline_room_id")
    )
    @OrderColumn(name = "amenity_order")
    private List<String> amenities = new ArrayList<>();

    protected BaselineRoomEntity() {
    }

    public BaselineRoomEntity(
            String baselineId,
            String roomNumber,
            int floor,
            String wing,
            String tier,
            BigDecimal nightlyRateInr,
            Integer gstRateOverridePct,
            int maxGuests,
            int sqm,
            String status,
            String housekeeping,
            String assignedAttendant,
            String currentReservationId,
            String image,
            List<String> amenities,
            Instant lastUpdated) {

        this.baselineId = baselineId;
        this.roomNumber = roomNumber;
        this.floor = floor;
        this.wing = wing;
        this.tier = tier;
        this.nightlyRateInr = nightlyRateInr;
        this.gstRateOverridePct = gstRateOverridePct;
        this.maxGuests = maxGuests;
        this.sqm = sqm;
        this.status = status;
        this.housekeeping = housekeeping;
        this.assignedAttendant = assignedAttendant;
        this.currentReservationId = currentReservationId;
        this.image = image;
        this.amenities = amenities == null
                ? new ArrayList<>()
                : new ArrayList<>(amenities);
        this.lastUpdated = lastUpdated;
    }

    public Long getId() {
        return id;
    }

    public String getBaselineId() {
        return baselineId;
    }

    public String getRoomNumber() {
        return roomNumber;
    }

    public int getFloor() {
        return floor;
    }

    public String getWing() {
        return wing;
    }

    public String getTier() {
        return tier;
    }

    public BigDecimal getNightlyRateInr() {
        return nightlyRateInr;
    }

    public Integer getGstRateOverridePct() {
        return gstRateOverridePct;
    }

    public int getMaxGuests() {
        return maxGuests;
    }

    public int getSqm() {
        return sqm;
    }

    public String getStatus() {
        return status;
    }

    public String getHousekeeping() {
        return housekeeping;
    }

    public String getAssignedAttendant() {
        return assignedAttendant;
    }

    public String getCurrentReservationId() {
        return currentReservationId;
    }

    public String getImage() {
        return image;
    }

    public List<String> getAmenities() {
        return amenities;
    }

    public Instant getLastUpdated() {
        return lastUpdated;
    }
}