package com.aurelia.hotel.persistence;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(
        name = "folio_items",
        indexes = {
                @Index(
                        name = "idx_folio_reservation",
                        columnList = "reservation_id"
                )
        }
)
public class FolioItemEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(
            name = "folio_key",
            nullable = false,
            unique = true,
            updatable = false
    )
    private String folioKey;

    private String reservationId;

    private String category;
    private String description;
    private String sacCode;

    private int quantity;

    private BigDecimal unitPriceInr;
    private BigDecimal amountInr;

    private String paymentMethod;

    private Instant createdAt;

    protected FolioItemEntity() {
    }

    public FolioItemEntity(
            String reservationId,
            String category,
            String description,
            String sacCode,
            int quantity,
            BigDecimal unitPriceInr,
            BigDecimal amountInr,
            String paymentMethod,
            Instant createdAt) {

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

    public Long getId() {
        return id;
    }

    public String getReservationId() {
        return reservationId;
    }

    public String getCategory() {
        return category;
    }

    public String getDescription() {
        return description;
    }

    public String getSacCode() {
        return sacCode;
    }

    public int getQuantity() {
        return quantity;
    }

    public BigDecimal getUnitPriceInr() {
        return unitPriceInr;
    }

    public BigDecimal getAmountInr() {
        return amountInr;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public String getFolioKey() {
        return folioKey;
    }

    public void setFolioKey(String folioKey) {
        this.folioKey = folioKey;
    }
}