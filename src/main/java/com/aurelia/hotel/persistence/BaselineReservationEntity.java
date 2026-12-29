package com.aurelia.hotel.persistence;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "audit_baseline_reservations")
public class BaselineReservationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String baselineId;
    private String reservationId;
    private String confirmationCode;

    private String guestName;
    private String guestPhone;
    private String guestEmail;
    private String idType;
    private String idLast4;
    private String companyGstin;
    private String loyaltyTier;
    private String source;
    private String roomTier;
    private String roomNumber;
    private String checkInDate;
    private String checkOutDate;

    private int nights;
    private BigDecimal nightlyRateInr;
    private String stage;

    private boolean idVerified;
    private boolean cardOrUpiPreAuth;
    private boolean digitalKeyIssued;
    private String digitalKeyCode;

    protected BaselineReservationEntity() {
    }

    public BaselineReservationEntity(
            String baselineId,
            String reservationId,
            String confirmationCode,
            String guestName,
            String guestPhone,
            String guestEmail,
            String idType,
            String idLast4,
            String companyGstin,
            String loyaltyTier,
            String source,
            String roomTier,
            String roomNumber,
            String checkInDate,
            String checkOutDate,
            int nights,
            BigDecimal nightlyRateInr,
            String stage,
            boolean idVerified,
            boolean cardOrUpiPreAuth,
            boolean digitalKeyIssued,
            String digitalKeyCode) {

        this.baselineId = baselineId;
        this.reservationId = reservationId;
        this.confirmationCode = confirmationCode;
        this.guestName = guestName;
        this.guestPhone = guestPhone;
        this.guestEmail = guestEmail;
        this.idType = idType;
        this.idLast4 = idLast4;
        this.companyGstin = companyGstin;
        this.loyaltyTier = loyaltyTier;
        this.source = source;
        this.roomTier = roomTier;
        this.roomNumber = roomNumber;
        this.checkInDate = checkInDate;
        this.checkOutDate = checkOutDate;
        this.nights = nights;
        this.nightlyRateInr = nightlyRateInr;
        this.stage = stage;
        this.idVerified = idVerified;
        this.cardOrUpiPreAuth = cardOrUpiPreAuth;
        this.digitalKeyIssued = digitalKeyIssued;
        this.digitalKeyCode = digitalKeyCode;
    }

    public Long getId() { return id; }
    public String getBaselineId() { return baselineId; }
    public String getReservationId() { return reservationId; }
    public String getConfirmationCode() { return confirmationCode; }
    public String getGuestName() { return guestName; }
    public String getGuestPhone() { return guestPhone; }
    public String getGuestEmail() { return guestEmail; }
    public String getIdType() { return idType; }
    public String getIdLast4() { return idLast4; }
    public String getCompanyGstin() { return companyGstin; }
    public String getLoyaltyTier() { return loyaltyTier; }
    public String getSource() { return source; }
    public String getRoomTier() { return roomTier; }
    public String getRoomNumber() { return roomNumber; }
    public String getCheckInDate() { return checkInDate; }
    public String getCheckOutDate() { return checkOutDate; }
    public int getNights() { return nights; }
    public BigDecimal getNightlyRateInr() { return nightlyRateInr; }
    public String getStage() { return stage; }
    public boolean isIdVerified() { return idVerified; }
    public boolean isCardOrUpiPreAuth() { return cardOrUpiPreAuth; }
    public boolean isDigitalKeyIssued() { return digitalKeyIssued; }
    public String getDigitalKeyCode() { return digitalKeyCode; }
}