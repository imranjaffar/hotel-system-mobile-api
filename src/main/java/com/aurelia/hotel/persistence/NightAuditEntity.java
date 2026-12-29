package com.aurelia.hotel.persistence;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(
        name = "night_audits",
        indexes = {
                @Index(
                        name = "idx_night_audit_business_date",
                        columnList = "business_date"
                )
        }
)
public class NightAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(
            name = "audit_key",
            nullable = false,
            unique = true,
            updatable = false
    )
    private String auditKey;

    private LocalDate businessDate;
    private Instant runAt;
    private String runBy;

    private int arrivals;
    private int departures;
    private int inHouseGuests;
    private int dirtyRooms;
    private int openMaintenanceTickets;

    @Column(precision = 19, scale = 2)
    private BigDecimal outstandingBalanceInr;

    protected NightAuditEntity() {
    }

    public NightAuditEntity(
            LocalDate businessDate,
            Instant runAt,
            String runBy,
            int arrivals,
            int departures,
            int inHouseGuests,
            int dirtyRooms,
            int openMaintenanceTickets,
            BigDecimal outstandingBalanceInr) {

        this.businessDate = businessDate;
        this.runAt = runAt;
        this.runBy = runBy;
        this.arrivals = arrivals;
        this.departures = departures;
        this.inHouseGuests = inHouseGuests;
        this.dirtyRooms = dirtyRooms;
        this.openMaintenanceTickets = openMaintenanceTickets;
        this.outstandingBalanceInr = outstandingBalanceInr;
    }

    public Long getId() { return id; }
    public LocalDate getBusinessDate() { return businessDate; }
    public Instant getRunAt() { return runAt; }
    public String getRunBy() { return runBy; }
    public int getArrivals() { return arrivals; }
    public int getDepartures() { return departures; }
    public int getInHouseGuests() { return inHouseGuests; }
    public int getDirtyRooms() { return dirtyRooms; }
    public int getOpenMaintenanceTickets() { return openMaintenanceTickets; }
    public BigDecimal getOutstandingBalanceInr() { return outstandingBalanceInr; }

    public String getAuditKey() {
        return auditKey;
    }

    public void setAuditKey(String auditKey) {
        this.auditKey = auditKey;
    }
}