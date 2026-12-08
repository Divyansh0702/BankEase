package com.bankease.transaction;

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
@Table(name = "bank_transfers")
public class BankTransfer {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String reference;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sender_account_id", nullable = false)
    private BankAccount senderAccount;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "receiver_account_id", nullable = false)
    private BankAccount receiverAccount;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private TransactionType type;

    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private TransactionStatus status;

    @Column(length = 240)
    private String remarks;

    private Instant scheduledFor;

    @Column(nullable = false, length = 100)
    private String idempotencyKey;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected BankTransfer() {}

    public BankTransfer(String reference, Customer customer, BankAccount senderAccount, BankAccount receiverAccount,
                        BigDecimal amount, TransactionType type, TransactionStatus status, String remarks,
                        Instant scheduledFor, String idempotencyKey) {
        this.reference = reference;
        this.customer = customer;
        this.senderAccount = senderAccount;
        this.receiverAccount = receiverAccount;
        this.amount = amount;
        this.type = type;
        this.status = status;
        this.remarks = remarks;
        this.scheduledFor = scheduledFor;
        this.idempotencyKey = idempotencyKey;
    }

    @PrePersist void onCreate() { createdAt = Instant.now(); }
    public Long getId() { return id; }
    public String getReference() { return reference; }
    public Customer getCustomer() { return customer; }
    public BankAccount getSenderAccount() { return senderAccount; }
    public BankAccount getReceiverAccount() { return receiverAccount; }
    public BigDecimal getAmount() { return amount; }
    public TransactionType getType() { return type; }
    public TransactionStatus getStatus() { return status; }
    public String getRemarks() { return remarks; }
    public Instant getScheduledFor() { return scheduledFor; }
    public Instant getCreatedAt() { return createdAt; }
}