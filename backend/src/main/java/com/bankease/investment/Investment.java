package com.bankease.investment;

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
@Table(name = "investments")
public class Investment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 40)
    private String reference;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "account_id", nullable = false)
    private BankAccount account;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 24)
    private InvestmentType type;
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal investedAmount;
    @Column(name = "monthly_contribution", precision = 19, scale = 2)
    private BigDecimal monthlyContribution;
    @Column(name = "annual_interest_rate", nullable = false, precision = 6, scale = 3)
    private BigDecimal annualInterestRate;
    @Column(name = "tenure_months", nullable = false)
    private int tenureMonths;
    @Column(name = "maturity_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal maturityAmount;
    @Column(name = "maturity_date", nullable = false)
    private Instant maturityDate;
    @Column(nullable = false, length = 20)
    private String status;
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected Investment() {}
    public Investment(String reference, Customer customer, BankAccount account, InvestmentType type,
                      BigDecimal investedAmount, BigDecimal monthlyContribution, BigDecimal annualInterestRate,
                      int tenureMonths, BigDecimal maturityAmount, Instant maturityDate) {
        this.reference = reference;
        this.customer = customer;
        this.account = account;
        this.type = type;
        this.investedAmount = investedAmount;
        this.monthlyContribution = monthlyContribution;
        this.annualInterestRate = annualInterestRate;
        this.tenureMonths = tenureMonths;
        this.maturityAmount = maturityAmount;
        this.maturityDate = maturityDate;
        this.status = "ACTIVE_SIMULATED";
    }
    @PrePersist void onCreate() { createdAt = Instant.now(); }
    public Long getId() { return id; }
    public String getReference() { return reference; }
    public Customer getCustomer() { return customer; }
    public BankAccount getAccount() { return account; }
    public InvestmentType getType() { return type; }
    public BigDecimal getInvestedAmount() { return investedAmount; }
    public BigDecimal getMonthlyContribution() { return monthlyContribution; }
    public BigDecimal getAnnualInterestRate() { return annualInterestRate; }
    public int getTenureMonths() { return tenureMonths; }
    public BigDecimal getMaturityAmount() { return maturityAmount; }
    public Instant getMaturityDate() { return maturityDate; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}