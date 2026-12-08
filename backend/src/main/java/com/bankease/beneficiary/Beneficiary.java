package com.bankease.beneficiary;

import com.bankease.account.BankAccount;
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
@Table(name = "beneficiaries", uniqueConstraints = @UniqueConstraint(columnNames = {"customer_id", "account_id"}))
public class Beneficiary {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "account_id", nullable = false)
    private BankAccount account;
    @Column(nullable = false, length = 80)
    private String nickname;
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected Beneficiary() {}
    public Beneficiary(Customer customer, BankAccount account, String nickname) {
        this.customer = customer;
        this.account = account;
        this.nickname = nickname;
    }
    @PrePersist void onCreate() { createdAt = Instant.now(); }
    public Long getId() { return id; }
    public Customer getCustomer() { return customer; }
    public BankAccount getAccount() { return account; }
    public String getNickname() { return nickname; }
    public Instant getCreatedAt() { return createdAt; }
}