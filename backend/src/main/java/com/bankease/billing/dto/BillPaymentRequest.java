package com.bankease.billing.dto;

import com.bankease.billing.BillCategory;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record BillPaymentRequest(
        @NotBlank @Size(min = 12, max = 12) String accountNumber,
        @NotNull BillCategory category,
        @NotBlank @Size(max = 100) String billReference,
        @NotNull @DecimalMin("0.01") @Digits(integer = 17, fraction = 2) BigDecimal amount) {}