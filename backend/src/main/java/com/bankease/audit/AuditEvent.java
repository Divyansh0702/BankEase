package com.bankease.audit;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "audit_events")
public class AuditEvent {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 254)
    private String actorEmail;
    @Column(nullable = false, length = 60)
    private String action;
    @Column(nullable = false, length = 60)
    private String resourceType;
    @Column(nullable = false, length = 80)
    private String resourceReference;
    @Column(nullable = false, length = 500)
    private String details;
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected AuditEvent() {}
    public AuditEvent(String actorEmail, String action, String resourceType, String resourceReference, String details) {
        this.actorEmail = actorEmail;
        this.action = action;
        this.resourceType = resourceType;
        this.resourceReference = resourceReference;
        this.details = details;
    }
    @PrePersist void onCreate() { createdAt = Instant.now(); }
    public Long getId() { return id; }
    public String getActorEmail() { return actorEmail; }
    public String getAction() { return action; }
    public String getResourceType() { return resourceType; }
    public String getResourceReference() { return resourceReference; }
    public String getDetails() { return details; }
    public Instant getCreatedAt() { return createdAt; }
}