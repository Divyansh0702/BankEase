package com.bankease.account.dto;

import com.bankease.account.AccountStatus;
import com.bankease.account.AccountType;
import com.bankease.account.BankAccount;
import java.math.BigDecimal;

public record AccountResponse(String accountNumber, AccountType accountType, BigDecimal balance,
                              AccountStatus accountStatus) {
    public static AccountResponse from(BankAccount account) {
        return new AccountResponse(account.getAccountNumber(), account.getAccountType(), account.getBalance(),
                account.getAccountStatus());
    }
}