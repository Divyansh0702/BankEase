package com.bankease.loan.dto;

import java.math.BigDecimal;

public record LoanEstimateResponse(String productCode, BigDecimal annualInterestRate, int tenureMonths,
                                   BigDecimal estimatedEmi, boolean eligible, String reason,
                                   boolean illustrative) {}