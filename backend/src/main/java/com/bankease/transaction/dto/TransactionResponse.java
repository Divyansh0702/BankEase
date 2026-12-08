package com.bankease.transaction.dto;

import com.bankease.transaction.LedgerDirection;
import com.bankease.transaction.LedgerEntry;
import java.math.BigDecimal;
import java.time.Instant;

public record TransactionResponse(String reference, String kind, String direction, BigDecimal amount,
                                  BigDecimal balanceAfter, String description, Instant createdAt) {
    public static TransactionResponse from(LedgerEntry entry) {
        BigDecimal signedAmount = entry.getDirection() == LedgerDirection.DEBIT
                ? entry.getAmount().negate() : entry.getAmount();
        return new TransactionResponse(entry.getReference(), entry.getKind().name(), entry.getDirection().name(),
                signedAmount, entry.getBalanceAfter(), entry.getDescription(), entry.getCreatedAt());
    }
}