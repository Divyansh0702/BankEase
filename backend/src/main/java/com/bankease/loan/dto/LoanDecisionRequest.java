package com.bankease.loan.dto;

import com.bankease.loan.LoanStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record LoanDecisionRequest(@NotNull LoanStatus status, @Size(max = 240) String reason) {}