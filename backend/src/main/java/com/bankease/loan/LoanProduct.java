package com.bankease.loan;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "loan_products")
public class LoanProduct {
    @Id @Column(length = 24)
    private String code;
    @Column(nullable = false, length = 80)
    private String name;
    @Column(name = "annual_interest_rate", nullable = false, precision = 6, scale = 3)
    private BigDecimal annualInterestRate;
    @Column(name = "min_tenure_months", nullable = false)
    private int minTenureMonths;
    @Column(name = "max_tenure_months", nullable = false)
    private int maxTenureMonths;
    @Column(name = "min_monthly_income", nullable = false, precision = 19, scale = 2)
    private BigDecimal minMonthlyIncome;
    @Column(nullable = false, length = 500)
    private String eligibility;

    protected LoanProduct() {}
    public LoanProduct(String code, String name, BigDecimal annualInterestRate, int minTenureMonths,
                       int maxTenureMonths, BigDecimal minMonthlyIncome, String eligibility) {
        this.code = code;
        this.name = name;
        this.annualInterestRate = annualInterestRate;
        this.minTenureMonths = minTenureMonths;
        this.maxTenureMonths = maxTenureMonths;
        this.minMonthlyIncome = minMonthlyIncome;
        this.eligibility = eligibility;
    }
    public String getCode() { return code; }
    public String getName() { return name; }
    public BigDecimal getAnnualInterestRate() { return annualInterestRate; }
    public int getMinTenureMonths() { return minTenureMonths; }
    public int getMaxTenureMonths() { return maxTenureMonths; }
    public BigDecimal getMinMonthlyIncome() { return minMonthlyIncome; }
    public String getEligibility() { return eligibility; }
}