package com.bankease.transaction.dto;

import com.bankease.transaction.BankTransfer;
import java.math.BigDecimal;
import java.time.Instant;

public record TransferResponse(String reference, String senderAccountNumber, String receiverAccountNumber,
                               BigDecimal amount, String type, String status, String message,
                               Instant createdAt, Instant scheduledFor) {
    public static TransferResponse from(BankTransfer transfer) {
        String message = transfer.getType().name().equals("SCHEDULED")
                ? "Scheduled transfer simulation. It will not execute automatically."
                : "Transfer completed successfully.";
        return new TransferResponse(transfer.getReference(), transfer.getSenderAccount().getAccountNumber(),
                transfer.getReceiverAccount().getAccountNumber(), transfer.getAmount(), transfer.getType().name(),
                transfer.getStatus().name(), message, transfer.getCreatedAt(), transfer.getScheduledFor());
    }
}