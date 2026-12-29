package com.aurelia.hotel.persistence;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "audit_baseline_folio_items")
public class BaselineFolioItemEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String baselineId;
    private String itemId;
    private String reservationId;
    private String category;
    private String description;
    private String sacCode;

    private int quantity;
    private BigDecimal unitPriceInr;
    private BigDecimal amountInr;
    private String paymentMethod;
    private Instant createdAt;

    protected BaselineFolioItemEntity() {
    }

    public BaselineFolioItemEntity(
            String baselineId,
            String itemId,
            String reservationId,
            String category,
            String description,
            String sacCode,
            int quantity,
            BigDecimal unitPriceInr,
            BigDecimal amountInr,
            String paymentMethod,
            Instant createdAt) {

        this.baselineId = baselineId;
        this.itemId = itemId;
        this.reservationId = reservationId;
        this.category = category;
        this.description = description;
        this.sacCode = sacCode;
        this.quantity = quantity;
        this.unitPriceInr = unitPriceInr;
        this.amountInr = amountInr;
        this.paymentMethod = paymentMethod;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public String getBaselineId() { return baselineId; }
    public String getItemId() { return itemId; }
    public String getReservationId() { return reservationId; }
    public String getCategory() { return category; }
    public String getDescription() { return description; }
    public String getSacCode() { return sacCode; }
    public int getQuantity() { return quantity; }
    public BigDecimal getUnitPriceInr() { return unitPriceInr; }
    public BigDecimal getAmountInr() { return amountInr; }
    public String getPaymentMethod() { return paymentMethod; }
    public Instant getCreatedAt() { return createdAt; }
}