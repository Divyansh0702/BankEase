package com.bankease.investment.dto;

import com.bankease.investment.InvestmentType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record InvestmentRequest(@NotBlank @Size(min = 12, max = 12) String accountNumber,
                                @NotNull InvestmentType type,
                                @NotNull @DecimalMin("1.00") @Digits(integer = 17, fraction = 2) BigDecimal amount,
                                @Min(1) int tenureMonths) {}