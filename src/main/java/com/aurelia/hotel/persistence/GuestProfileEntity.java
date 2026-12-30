package com.aurelia.hotel.persistence;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "guest_profiles",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_guest_identity_key",
                        columnNames = "identity_key"
                )
        }
)
public class GuestProfileEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(
            name = "guest_key",
            nullable = false,
            unique = true,
            updatable = false
    )
    private String guestKey;

    @Column(
            name = "identity_key",
            nullable = false,
            unique = true
    )
    private String identityKey;

    private String guestName;
    private String guestPhone;
    private String guestEmail;
    private String loyaltyTier;

    @ElementCollection
    @org.hibernate.annotations.BatchSize(size = 50)
    @CollectionTable(
            name = "guest_profile_preferences",
            joinColumns = @JoinColumn(name = "profile_id")
    )
    @OrderColumn(name = "preference_order")
    private List<String> preferences = new ArrayList<>();

    private String notes;

    private Instant createdAt;
    private Instant updatedAt;

    protected GuestProfileEntity() {
    }

    public GuestProfileEntity(
            String identityKey,
            String guestName,
            String guestPhone,
            String guestEmail,
            String loyaltyTier,
            List<String> preferences,
            String notes,
            Instant createdAt,
            Instant updatedAt) {

        this.identityKey = identityKey;
        this.guestName = guestName;
        this.guestPhone = guestPhone;
        this.guestEmail = guestEmail;
        this.loyaltyTier = loyaltyTier;

        this.preferences = preferences == null
                ? new ArrayList<>()
                : new ArrayList<>(preferences);

        this.notes = notes;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public Long getId() {
        return id;
    }

    public String getIdentityKey() {
        return identityKey;
    }

    public String getGuestName() {
        return guestName;
    }

    public String getGuestPhone() {
        return guestPhone;
    }

    public String getGuestEmail() {
        return guestEmail;
    }

    public String getLoyaltyTier() {
        return loyaltyTier;
    }

    public List<String> getPreferences() {
        return preferences;
    }

    public String getNotes() {
        return notes;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public String getGuestKey() {
        return guestKey;
    }

    public void setGuestKey(String guestKey) {
        this.guestKey = guestKey;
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

    public void setLoyaltyTier(String loyaltyTier) {
        this.loyaltyTier = loyaltyTier;
    }

    public void setPreferences(List<String> preferences) {
        this.preferences = preferences == null
                ? new ArrayList<>()
                : new ArrayList<>(preferences);
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}