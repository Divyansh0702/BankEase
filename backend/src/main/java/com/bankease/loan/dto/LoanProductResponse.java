package com.bankease.loan.dto;

import com.bankease.loan.LoanProduct;
import java.math.BigDecimal;

public record LoanProductResponse(String code, String name, BigDecimal annualInterestRate,
                                  int minTenureMonths, int maxTenureMonths,
                                  BigDecimal minMonthlyIncome, String eligibility) {
    public static LoanProductResponse from(LoanProduct product) {
        return new LoanProductResponse(product.getCode(), product.getName(), product.getAnnualInterestRate(),
                product.getMinTenureMonths(), product.getMaxTenureMonths(), product.getMinMonthlyIncome(),
                product.getEligibility());
    }
}