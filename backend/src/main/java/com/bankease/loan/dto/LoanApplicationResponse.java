package com.bankease.loan.dto;

import com.bankease.loan.LoanApplication;
import java.math.BigDecimal;
import java.time.Instant;

public record LoanApplicationResponse(Long id, String reference, String productCode, String productName,
                                      BigDecimal amount, int tenureMonths, String purpose, BigDecimal estimatedEmi,
                                      String status, String decisionReason, String decidedBy,
                                      Instant decidedAt, Instant createdAt) {
    public static LoanApplicationResponse from(LoanApplication application) {
        return new LoanApplicationResponse(application.getId(), application.getReference(),
                application.getProduct().getCode(), application.getProduct().getName(), application.getAmount(),
                application.getTenureMonths(), application.getPurpose(), application.getEstimatedEmi(),
                application.getStatus().name(), application.getDecisionReason(), application.getDecidedBy(),
                application.getDecidedAt(), application.getCreatedAt());
    }
}