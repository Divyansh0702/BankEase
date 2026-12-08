package com.bankease.billing;

import com.bankease.account.BankAccount;
import com.bankease.customer.Customer;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "bill_payments")
public class BillPayment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 40)
    private String reference;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "account_id", nullable = false)
    private BankAccount account;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private BillCategory category;
    @Column(name = "bill_reference", nullable = false, length = 100)
    private String billReference;
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;
    @Column(nullable = false, length = 20)
    private String status;
    @Column(nullable = false, length = 100)
    private String idempotencyKey;
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected BillPayment() {}
    public BillPayment(String reference, Customer customer, BankAccount account, BillCategory category,
                       String billReference, BigDecimal amount, String idempotencyKey) {
        this.reference = reference;
        this.customer = customer;
        this.account = account;
        this.category = category;
        this.billReference = billReference;
        this.amount = amount;
        this.status = "PAID_SIMULATED";
        this.idempotencyKey = idempotencyKey;
    }
    @PrePersist void onCreate() { createdAt = Instant.now(); }
    public Long getId() { return id; }
    public String getReference() { return reference; }
    public Customer getCustomer() { return customer; }
    public BankAccount getAccount() { return account; }
    public BillCategory getCategory() { return category; }
    public String getBillReference() { return billReference; }
    public BigDecimal getAmount() { return amount; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}