package com.bankease.account;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bankease.audit.AuditService;
import com.bankease.customer.Customer;
import com.bankease.exception.ApiException;
import com.bankease.transaction.LedgerDirection;
import com.bankease.transaction.LedgerEntry;
import com.bankease.transaction.LedgerEntryRepository;
import com.bankease.transaction.LedgerKind;
import com.bankease.transaction.ReferenceGenerator;

@Service
public class AccountService {
    private final BankAccountRepository accountRepository;
    private final LedgerEntryRepository ledgerRepository;
    private final AuditService auditService;
    private final ReferenceGenerator references;
    private final BigDecimal initialBalance;
    private final SecureRandom secureRandom = new SecureRandom();

    public AccountService(BankAccountRepository accountRepository, LedgerEntryRepository ledgerRepository,
                         AuditService auditService, ReferenceGenerator references,
                         @Value("${app.account.initial-balance:10000.00}") BigDecimal initialBalance) {
        this.accountRepository = accountRepository;
        this.ledgerRepository = ledgerRepository;
        this.auditService = auditService;
        this.references = references;
        if (initialBalance.signum() < 0) {
            throw new IllegalArgumentException("Initial account balance must not be negative.");
        }
        this.initialBalance = initialBalance;
    }

    @Transactional
    public BankAccount createDefaultAccount(Customer customer) {
        for (int attempt = 0; attempt < 10; attempt++) {
            String number = Long.toString(secureRandom.nextLong(100_000_000_000L, 1_000_000_000_000L));
            if (!accountRepository.existsByAccountNumber(number)) {
                BankAccount account = accountRepository.save(new BankAccount(number, AccountType.CHECKING, customer));
                if (initialBalance.signum() > 0) {
                    account.credit(initialBalance);
                    account = accountRepository.save(account);
                    recordOpeningCredit(account);
                }
                return account;
            }
        }
        throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Unable to create an account. Please try again.");
    }

    @Transactional
    public int backfillUninitializedAccounts() {
        if (initialBalance.signum() <= 0) return 0;
        List<BankAccount> accounts = accountRepository.lockUninitializedAccounts();
        for (BankAccount account : accounts) {
            account.credit(initialBalance);
            recordOpeningCredit(account);
        }
        return accounts.size();
    }

    @Transactional(readOnly = true)
    public List<BankAccount> findForCustomer(String email) {
        return accountRepository.findAllByCustomer_EmailIgnoreCase(email);
    }

    private void recordOpeningCredit(BankAccount account) {
        String reference = references.next("OPEN");
        ledgerRepository.save(new LedgerEntry(account, reference, LedgerKind.ADJUSTMENT,
                LedgerDirection.CREDIT, initialBalance, account.getBalance(), "Simulated opening balance"));
        auditService.record("SYSTEM", "SIMULATED_OPENING_BALANCE", "ACCOUNT", account.getAccountNumber(),
                "reference=" + reference + "; amount=" + initialBalance);
    }
}