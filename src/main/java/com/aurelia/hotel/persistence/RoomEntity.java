package com.aurelia.hotel.persistence;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "rooms",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_rooms_number",
                        columnNames = "number"
                )
        },
        indexes = {
                @Index(
                        name = "idx_rooms_status",
                        columnList = "status"
                ),
                @Index(
                        name = "idx_rooms_housekeeping",
                        columnList = "housekeeping"
                ),
                @Index(
                        name = "idx_rooms_tier",
                        columnList = "tier"
                )
        }
)
public class RoomEntity {

    // ============================================================
    // DATABASE-GENERATED PRIMARY KEY
    // ============================================================

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ============================================================
    // ROOM BUSINESS IDENTIFIER
    // ============================================================

    @Column(
            name = "number",
            nullable = false,
            unique = true
    )
    private String number;

    // ============================================================
    // ROOM INFORMATION
    // ============================================================

    private Integer floor;

    private String wing;

    private String tier;

    @Column(precision = 19, scale = 2)
    private BigDecimal nightlyRateInr;

    private Integer gstRateOverridePct;

    private Integer maxGuests;

    private Integer sqm;

    private String status;

    private String housekeeping;

    private String assignedAttendant;

    // Existing reservation reference.
    // This will require migration when reservation IDs become Long.
    private String currentReservationId;

    private String image;

    // ============================================================
    // ROOM AMENITIES
    // ============================================================

    @ElementCollection
    @org.hibernate.annotations.BatchSize(size = 50)
    @CollectionTable(
            name = "room_amenities",
            joinColumns = @JoinColumn(name = "room_id")
    )
    @Column(name = "amenity")
    @OrderColumn(name = "amenity_order")
    private List<String> amenities = new ArrayList<>();

    private Instant lastUpdated;

    // ============================================================
    // JPA CONSTRUCTOR
    // ============================================================

    protected RoomEntity() {
    }

    // ============================================================
    // APPLICATION CONSTRUCTOR
    // ============================================================

    public RoomEntity(
            String number,
            Integer floor,
            String wing,
            String tier,
            BigDecimal nightlyRateInr,
            Integer gstRateOverridePct,
            Integer maxGuests,
            Integer sqm,
            String status,
            String housekeeping,
            String assignedAttendant,
            String currentReservationId,
            String image,
            List<String> amenities,
            Instant lastUpdated) {

        this.number = number;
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

    // ============================================================
    // GETTERS
    // ============================================================

    public Long getId() {
        return id;
    }

    public String getNumber() {
        return number;
    }

    public Integer getFloor() {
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

    public Integer getMaxGuests() {
        return maxGuests;
    }

    public Integer getSqm() {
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

    public void setId(Long id) {
        this.id = id;
    }

    public void setNumber(String number) {
        this.number = number;
    }

    public void setFloor(Integer floor) {
        this.floor = floor;
    }

    public void setWing(String wing) {
        this.wing = wing;
    }

    public void setTier(String tier) {
        this.tier = tier;
    }

    public void setNightlyRateInr(BigDecimal nightlyRateInr) {
        this.nightlyRateInr = nightlyRateInr;
    }

    public void setGstRateOverridePct(Integer gstRateOverridePct) {
        this.gstRateOverridePct = gstRateOverridePct;
    }

    public void setMaxGuests(Integer maxGuests) {
        this.maxGuests = maxGuests;
    }

    public void setSqm(Integer sqm) {
        this.sqm = sqm;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public void setHousekeeping(String housekeeping) {
        this.housekeeping = housekeeping;
    }

    public void setAssignedAttendant(String assignedAttendant) {
        this.assignedAttendant = assignedAttendant;
    }

    public void setCurrentReservationId(String currentReservationId) {
        this.currentReservationId = currentReservationId;
    }

    public void setImage(String image) {
        this.image = image;
    }

    public void setAmenities(List<String> amenities) {
        this.amenities = amenities;
    }

    public void setLastUpdated(Instant lastUpdated) {
        this.lastUpdated = lastUpdated;
    }
}


