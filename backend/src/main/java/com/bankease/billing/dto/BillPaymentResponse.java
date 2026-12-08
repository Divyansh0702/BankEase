package com.bankease.billing.dto;

import com.bankease.billing.BillPayment;
import java.math.BigDecimal;
import java.time.Instant;

public record BillPaymentResponse(String reference, String category, String billReference, String accountNumber,
                                 BigDecimal amount, String status, boolean simulated, Instant paidAt) {
    public static BillPaymentResponse from(BillPayment payment) {
        return new BillPaymentResponse(payment.getReference(), payment.getCategory().name(),
                payment.getBillReference(), payment.getAccount().getAccountNumber(), payment.getAmount(),
                payment.getStatus(), true, payment.getCreatedAt());
    }
}