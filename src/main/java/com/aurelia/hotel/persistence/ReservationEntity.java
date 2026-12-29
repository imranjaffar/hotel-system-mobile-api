package com.aurelia.hotel.persistence;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(
        name = "reservations",
        indexes = {
                @Index(
                        name = "idx_reservations_stage",
                        columnList = "stage"
                ),
                @Index(
                        name = "idx_reservations_room",
                        columnList = "room_number"
                ),
                @Index(
                        name = "idx_reservations_checked_out",
                        columnList = "checked_out"
                ),
                @Index(
                        name = "idx_reservations_dates",
                        columnList = "check_in_date,check_out_date"
                )
        },
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_reservation_confirmation",
                        columnNames = "confirmation_code"
                )
        }
)
@Getter
@Setter
public class ReservationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(
            name = "reservation_key",
            nullable = false,
            unique = true,
            updatable = false
    )
    private String reservationKey;

    @Column(name = "confirmation_code", nullable = false)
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

    private String stage;

    private String checkInDate;
    private String checkOutDate;

    private int nights;

    private BigDecimal nightlyRateInr;

    private boolean idVerified;
    private boolean cardOrUpiPreAuth;

    private Boolean digitalKeyIssued;
    private String digitalKeyCode;

    private boolean checkedOut;
    private Instant checkedOutAt;

    private String checkoutPaymentMethod;
    private Boolean digitalKeyDisabled;



    public ReservationEntity(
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
            String stage,
            String checkInDate,
            String checkOutDate,
            int nights,
            BigDecimal nightlyRateInr,
            boolean idVerified,
            boolean cardOrUpiPreAuth,
            Boolean digitalKeyIssued,
            String digitalKeyCode,
            boolean checkedOut,
            Instant checkedOutAt,
            String checkoutPaymentMethod,
            Boolean digitalKeyDisabled) {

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
        this.stage = stage;
        this.checkInDate = checkInDate;
        this.checkOutDate = checkOutDate;
        this.nights = nights;
        this.nightlyRateInr = nightlyRateInr;
        this.idVerified = idVerified;
        this.cardOrUpiPreAuth = cardOrUpiPreAuth;
        this.digitalKeyIssued = digitalKeyIssued;
        this.digitalKeyCode = digitalKeyCode;
        this.checkedOut = checkedOut;
        this.checkedOutAt = checkedOutAt;
        this.checkoutPaymentMethod = checkoutPaymentMethod;
        this.digitalKeyDisabled = digitalKeyDisabled;
    }

    public ReservationEntity() {

    }

    public void setConfirmationCode(String confirmationCode) {
        this.confirmationCode = confirmationCode;
    }

    public void setGuestName(String guestName) {
        this.guestName = guestName;
    }

    public void setGuestPhone(String guestPhone) {
        this.guestPhone = guestPhone;
    }

    public void setGuestEmail(String guestEmail) {
        this.guestEmail = guestEmail;
    }

    public void setIdType(String idType) {
        this.idType = idType;
    }

    public void setIdLast4(String idLast4) {
        this.idLast4 = idLast4;
    }

    public void setCompanyGstin(String companyGstin) {
        this.companyGstin = companyGstin;
    }

    public void setLoyaltyTier(String loyaltyTier) {
        this.loyaltyTier = loyaltyTier;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public void setRoomTier(String roomTier) {
        this.roomTier = roomTier;
    }

    public void setRoomNumber(String roomNumber) {
        this.roomNumber = roomNumber;
    }

    public void setStage(String stage) {
        this.stage = stage;
    }

    public void setCheckInDate(String checkInDate) {
        this.checkInDate = checkInDate;
    }

    public void setCheckOutDate(String checkOutDate) {
        this.checkOutDate = checkOutDate;
    }

    public void setNights(int nights) {
        this.nights = nights;
    }

    public void setNightlyRateInr(BigDecimal nightlyRateInr) {
        this.nightlyRateInr = nightlyRateInr;
    }

    public void setIdVerified(boolean idVerified) {
        this.idVerified = idVerified;
    }

    public void setCardOrUpiPreAuth(boolean cardOrUpiPreAuth) {
        this.cardOrUpiPreAuth = cardOrUpiPreAuth;
    }

    public void setDigitalKeyIssued(Boolean digitalKeyIssued) {
        this.digitalKeyIssued = digitalKeyIssued;
    }

    public void setDigitalKeyCode(String digitalKeyCode) {
        this.digitalKeyCode = digitalKeyCode;
    }

    public void setCheckedOut(boolean checkedOut) {
        this.checkedOut = checkedOut;
    }

    public void setCheckedOutAt(Instant checkedOutAt) {
        this.checkedOutAt = checkedOutAt;
    }

    public void setCheckoutPaymentMethod(String checkoutPaymentMethod) {
        this.checkoutPaymentMethod = checkoutPaymentMethod;
    }

    public void setDigitalKeyDisabled(Boolean digitalKeyDisabled) {
        this.digitalKeyDisabled = digitalKeyDisabled;
    }


    public String getReservationKey() {
        return reservationKey;
    }

    public void setReservationKey(String reservationKey) {
        this.reservationKey = reservationKey;
    }
}