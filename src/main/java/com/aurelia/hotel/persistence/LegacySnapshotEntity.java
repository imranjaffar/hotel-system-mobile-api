package com.aurelia.hotel.persistence;

import jakarta.persistence.*;

@Entity
@Table(
        name = "hotel_state",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_hotel_state_legacy_key",
                        columnNames = "legacy_key"
                )
        }
)
public class LegacySnapshotEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(
            name = "legacy_key",
            nullable = false,
            unique = true
    )
    private String legacyKey;

    @Column(
            columnDefinition = "text",
            nullable = false
    )
    private String payload;

    protected LegacySnapshotEntity() {
    }

    public LegacySnapshotEntity(
            String legacyKey,
            String payload) {

        this.legacyKey = legacyKey;
        this.payload = payload;
    }

    public Long getId() { return id; }
    public String getLegacyKey() { return legacyKey; }
    public String getPayload() { return payload; }
}