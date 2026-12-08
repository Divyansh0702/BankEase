package com.bankease.security;

import com.bankease.customer.Customer;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;

@Entity
@Table(name = "idempotency_records", uniqueConstraints = @UniqueConstraint(columnNames = {"customer_id", "idempotency_key"}))
public class IdempotencyRecord {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;
    @Column(name = "idempotency_key", nullable = false, length = 100)
    private String idempotencyKey;
    @Column(nullable = false, length = 30)
    private String operation;
    @Column(name = "resource_reference", nullable = false, length = 40)
    private String resourceReference;
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected IdempotencyRecord() {}
    public IdempotencyRecord(Customer customer, String idempotencyKey, String operation, String resourceReference) {
        this.customer = customer;
        this.idempotencyKey = idempotencyKey;
        this.operation = operation;
        this.resourceReference = resourceReference;
    }
    @PrePersist void onCreate() { createdAt = Instant.now(); }
    public Customer getCustomer() { return customer; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public String getOperation() { return operation; }
    public String getResourceReference() { return resourceReference; }
}