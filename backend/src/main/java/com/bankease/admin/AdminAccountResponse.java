package com.bankease.admin;

import com.bankease.account.BankAccount;
import java.math.BigDecimal;

public record AdminAccountResponse(String accountNumber, String accountType, BigDecimal balance,
                                   String accountStatus, String customerName, String customerEmail) {
    public static AdminAccountResponse from(BankAccount account) {
        return new AdminAccountResponse(account.getAccountNumber(), account.getAccountType().name(),
                account.getBalance(), account.getAccountStatus().name(), account.getCustomer().getName(),
                account.getCustomer().getEmail());
    }
}