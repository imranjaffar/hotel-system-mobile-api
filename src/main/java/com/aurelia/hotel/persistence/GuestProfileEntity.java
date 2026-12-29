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
}