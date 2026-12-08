package com.bankease.transaction.dto;

import com.bankease.transaction.TransactionType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;

public record TransferRequest(
        @NotBlank @Size(min = 12, max = 12) String senderAccountNumber,
        @NotNull Long beneficiaryId,
        @NotNull @DecimalMin("0.01") @Digits(integer = 17, fraction = 2) BigDecimal amount,
        @NotNull TransactionType type,
        Instant scheduledFor,
        @Size(max = 240) String remarks) {}