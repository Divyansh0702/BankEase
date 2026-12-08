package com.bankease.audit;

import org.springframework.stereotype.Service;

@Service
public class AuditService {
    private final AuditEventRepository repository;

    public AuditService(AuditEventRepository repository) { this.repository = repository; }

    public void record(String actor, String action, String resourceType, String reference, String details) {
        repository.save(new AuditEvent(actor, action, resourceType, reference, details));
    }
}