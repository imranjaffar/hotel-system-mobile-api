package com.aurelia.hotel.persistence;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(
        name = "hotel_migrations",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_hotel_migration_id",
                        columnNames = "migration_id"
                )
        }
)
public class HotelMigrationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(
            name = "migration_id",
            nullable = false,
            unique = true
    )
    private String migrationId;

    private Instant completedAt;

    protected HotelMigrationEntity() {
    }

    public HotelMigrationEntity(
            String migrationId,
            Instant completedAt) {

        this.migrationId = migrationId;
        this.completedAt = completedAt;
    }

    public Long getId() {
        return id;
    }

    public String getMigrationId() {
        return migrationId;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }
}