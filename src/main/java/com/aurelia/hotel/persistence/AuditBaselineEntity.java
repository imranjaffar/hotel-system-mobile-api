package com.aurelia.hotel.persistence;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "audit_baseline")
public class AuditBaselineEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "baseline_key", unique = true, nullable = false)
    private String baselineKey;

    private Instant capturedAt;
    private String label;
    private String propertyName;
    private String propertyGstin;
    private String propertyAddress;
    private String currency;

    private BigDecimal lowSlabMaxInr;
    private BigDecimal midSlabMaxInr;
    private int midSlabRatePct;
    private int highSlabRatePct;
    private int diningGstRatePct;
    private int spaGstRatePct;

    protected AuditBaselineEntity() {
    }

    public AuditBaselineEntity(
            String baselineKey,
            Instant capturedAt,
            String label,
            String propertyName,
            String propertyGstin,
            String propertyAddress,
            String currency,
            BigDecimal lowSlabMaxInr,
            BigDecimal midSlabMaxInr,
            int midSlabRatePct,
            int highSlabRatePct,
            int diningGstRatePct,
            int spaGstRatePct) {

        this.baselineKey = baselineKey;
        this.capturedAt = capturedAt;
        this.label = label;
        this.propertyName = propertyName;
        this.propertyGstin = propertyGstin;
        this.propertyAddress = propertyAddress;
        this.currency = currency;
        this.lowSlabMaxInr = lowSlabMaxInr;
        this.midSlabMaxInr = midSlabMaxInr;
        this.midSlabRatePct = midSlabRatePct;
        this.highSlabRatePct = highSlabRatePct;
        this.diningGstRatePct = diningGstRatePct;
        this.spaGstRatePct = spaGstRatePct;
    }

    public Long getId() { return id; }
    public String getBaselineKey() { return baselineKey; }
    public Instant getCapturedAt() { return capturedAt; }
    public String getLabel() { return label; }
    public String getPropertyName() { return propertyName; }
    public String getPropertyGstin() { return propertyGstin; }
    public String getPropertyAddress() { return propertyAddress; }
    public String getCurrency() { return currency; }
    public BigDecimal getLowSlabMaxInr() { return lowSlabMaxInr; }
    public BigDecimal getMidSlabMaxInr() { return midSlabMaxInr; }
    public int getMidSlabRatePct() { return midSlabRatePct; }
    public int getHighSlabRatePct() { return highSlabRatePct; }
    public int getDiningGstRatePct() { return diningGstRatePct; }
    public int getSpaGstRatePct() { return spaGstRatePct; }
}