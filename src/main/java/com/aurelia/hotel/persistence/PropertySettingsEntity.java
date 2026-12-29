package com.aurelia.hotel.persistence;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "property_settings")
public class PropertySettingsEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "property_key", nullable = false, unique = true)
    private String propertyKey;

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

    protected PropertySettingsEntity() {
    }

    public PropertySettingsEntity(
            String propertyKey,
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

        this.propertyKey = propertyKey;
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
    public String getPropertyKey() { return propertyKey; }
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


    public void setPropertyKey(String propertyKey) {
        this.propertyKey = propertyKey;
    }

    public void setPropertyName(String propertyName) {
        this.propertyName = propertyName;
    }

    public void setPropertyGstin(String propertyGstin) {
        this.propertyGstin = propertyGstin;
    }

    public void setPropertyAddress(String propertyAddress) {
        this.propertyAddress = propertyAddress;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public void setLowSlabMaxInr(BigDecimal lowSlabMaxInr) {
        this.lowSlabMaxInr = lowSlabMaxInr;
    }

    public void setMidSlabMaxInr(BigDecimal midSlabMaxInr) {
        this.midSlabMaxInr = midSlabMaxInr;
    }

    public void setMidSlabRatePct(int midSlabRatePct) {
        this.midSlabRatePct = midSlabRatePct;
    }

    public void setHighSlabRatePct(int highSlabRatePct) {
        this.highSlabRatePct = highSlabRatePct;
    }

    public void setDiningGstRatePct(int diningGstRatePct) {
        this.diningGstRatePct = diningGstRatePct;
    }

    public void setSpaGstRatePct(int spaGstRatePct) {
        this.spaGstRatePct = spaGstRatePct;
    }
}