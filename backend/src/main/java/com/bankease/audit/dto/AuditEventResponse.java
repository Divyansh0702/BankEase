package com.bankease.audit.dto;

import com.bankease.audit.AuditEvent;
import java.time.Instant;

public record AuditEventResponse(Long id, String actorEmail, String action, String resourceType,
                                 String resourceReference, String details, Instant createdAt) {
    public static AuditEventResponse from(AuditEvent event) {
        return new AuditEventResponse(event.getId(), event.getActorEmail(), event.getAction(),
                event.getResourceType(), event.getResourceReference(), event.getDetails(), event.getCreatedAt());
    }
}