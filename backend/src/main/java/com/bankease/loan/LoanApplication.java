package com.bankease.loan;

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
@Table(name = "loan_applications")
public class LoanApplication {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 40)
    private String reference;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;
    @ManyToOne(fetch = FetchType.EAGER, optional = false) @JoinColumn(name = "product_code", nullable = false)
    private LoanProduct product;
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;
    @Column(name = "tenure_months", nullable = false)
    private int tenureMonths;
    @Column(nullable = false, length = 240)
    private String purpose;
    @Column(name = "estimated_emi", nullable = false, precision = 19, scale = 2)
    private BigDecimal estimatedEmi;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private LoanStatus status;
    @Column(name = "decision_reason", length = 240)
    private String decisionReason;
    @Column(name = "decided_by", length = 254)
    private String decidedBy;
    @Column(name = "decided_at")
    private Instant decidedAt;
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected LoanApplication() {}
    public LoanApplication(String reference, Customer customer, LoanProduct product, BigDecimal amount,
                           int tenureMonths, String purpose, BigDecimal estimatedEmi) {
        this.reference = reference;
        this.customer = customer;
        this.product = product;
        this.amount = amount;
        this.tenureMonths = tenureMonths;
        this.purpose = purpose;
        this.estimatedEmi = estimatedEmi;
        this.status = LoanStatus.PENDING;
    }
    @PrePersist void onCreate() { createdAt = Instant.now(); }
    public void decide(LoanStatus status, String reason, String actor) {
        this.status = status;
        this.decisionReason = reason;
        this.decidedBy = actor;
        this.decidedAt = Instant.now();
    }
    public Long getId() { return id; }
    public String getReference() { return reference; }
    public Customer getCustomer() { return customer; }
    public LoanProduct getProduct() { return product; }
    public BigDecimal getAmount() { return amount; }
    public int getTenureMonths() { return tenureMonths; }
    public String getPurpose() { return purpose; }
    public BigDecimal getEstimatedEmi() { return estimatedEmi; }
    public LoanStatus getStatus() { return status; }
    public String getDecisionReason() { return decisionReason; }
    public String getDecidedBy() { return decidedBy; }
    public Instant getDecidedAt() { return decidedAt; }
    public Instant getCreatedAt() { return createdAt; }
}