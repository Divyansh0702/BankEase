package com.bankease.beneficiary.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BeneficiaryRequest(@NotBlank @Size(min = 12, max = 12) String accountNumber,
                                 @NotBlank @Size(max = 80) String nickname) {}