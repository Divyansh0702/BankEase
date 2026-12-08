package com.bankease.investment.dto;

import com.bankease.investment.Investment;
import java.math.BigDecimal;
import java.time.Instant;

public record InvestmentResponse(String reference, String type, BigDecimal investedAmount,
                                BigDecimal monthlyContribution,
                                BigDecimal annualInterestRate, int tenureMonths,
                                BigDecimal maturityAmount, Instant maturityDate, String status,
                                Instant createdAt) {
    public static InvestmentResponse from(Investment investment) {
        return new InvestmentResponse(investment.getReference(), investment.getType().name(),
            investment.getInvestedAmount(), investment.getMonthlyContribution(), investment.getAnnualInterestRate(), investment.getTenureMonths(),
                investment.getMaturityAmount(), investment.getMaturityDate(), investment.getStatus(),
                investment.getCreatedAt());
    }
}