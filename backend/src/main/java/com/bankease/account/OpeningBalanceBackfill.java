package com.bankease.account;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class OpeningBalanceBackfill implements ApplicationRunner {
    private final AccountService accountService;

    public OpeningBalanceBackfill(AccountService accountService) {
        this.accountService = accountService;
    }

    @Override
    public void run(ApplicationArguments arguments) {
        accountService.backfillUninitializedAccounts();
    }
}