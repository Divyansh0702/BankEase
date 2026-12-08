package com.bankease.beneficiary.dto;

import com.bankease.beneficiary.Beneficiary;
import java.time.Instant;

public record BeneficiaryResponse(Long id, String nickname, String accountNumber, String accountType,
                                  String accountStatus, Instant createdAt) {
    public static BeneficiaryResponse from(Beneficiary beneficiary) {
        return new BeneficiaryResponse(beneficiary.getId(), beneficiary.getNickname(),
                beneficiary.getAccount().getAccountNumber(), beneficiary.getAccount().getAccountType().name(),
                beneficiary.getAccount().getAccountStatus().name(), beneficiary.getCreatedAt());
    }
}