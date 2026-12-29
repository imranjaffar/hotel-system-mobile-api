package com.aurelia.hotel.persistence;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
        name = "audit_log",
        indexes = @Index(
                name = "idx_audit_timestamp",
                columnList = "timestamp"
        )
)
public class AuditLogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(
            name = "audit_key",
            nullable = false,
            unique = true,
            updatable = false
    )
    private String auditKey;

    private Instant timestamp;
    private String actor;
    private String category;
    private String action;
    private String summary;
    private String entityId;

    protected AuditLogEntity() {
    }

    public AuditLogEntity(
            Instant timestamp,
            String actor,
            String category,
            String action,
            String summary,
            String entityId) {

        this.timestamp = timestamp;
        this.actor = actor;
        this.category = category;
        this.action = action;
        this.summary = summary;
        this.entityId = entityId;
    }

    public Long getId() { return id; }
    public String getAuditKey() { return auditKey; }
    public Instant getTimestamp() { return timestamp; }
    public String getActor() { return actor; }
    public String getCategory() { return category; }
    public String getAction() { return action; }
    public String getSummary() { return summary; }
    public String getEntityId() { return entityId; }

    public void setAuditKey(String auditKey) { this.auditKey = auditKey; }
}