package com.bankease.transaction;

import com.bankease.account.AccountStatus;
import com.bankease.account.BankAccount;
import com.bankease.account.BankAccountRepository;
import com.bankease.customer.Customer;
import com.bankease.customer.CustomerRepository;
import com.bankease.customer.CustomerStatus;
import com.bankease.exception.ApiException;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
public class FinancialOperations {
    private final CustomerRepository customerRepository;
    private final BankAccountRepository accountRepository;
    private final LedgerEntryRepository ledgerRepository;
    private final BigDecimal transferSingleLimit;
    private final BigDecimal dailyDebitLimit;
    private final BigDecimal billPaymentLimit;
    private final BigDecimal investmentLimit;

    public FinancialOperations(CustomerRepository customerRepository, BankAccountRepository accountRepository,
            LedgerEntryRepository ledgerRepository,
            @Value("${app.limits.transfer-single:5000.00}") BigDecimal transferSingleLimit,
            @Value("${app.limits.daily-debit:10000.00}") BigDecimal dailyDebitLimit,
            @Value("${app.limits.bill-payment:2500.00}") BigDecimal billPaymentLimit,
            @Value("${app.limits.investment:15000.00}") BigDecimal investmentLimit) {
        this.customerRepository = customerRepository;
        this.accountRepository = accountRepository;
        this.ledgerRepository = ledgerRepository;
        this.transferSingleLimit = transferSingleLimit;
        this.dailyDebitLimit = dailyDebitLimit;
        this.billPaymentLimit = billPaymentLimit;
        this.investmentLimit = investmentLimit;
    }

    public Customer lockCustomer(String email) {
        Customer customer = customerRepository.lockByEmail(email)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Customer session is no longer active."));
        if (customer.getStatus() != CustomerStatus.ACTIVE) {
            throw new ApiException(HttpStatus.FORBIDDEN, "This customer account is locked.");
        }
        return customer;
    }

    public BankAccount findOwnedAccount(String email, String accountNumber) {
        return accountRepository.findByAccountNumber(accountNumber)
                .filter(account -> account.getCustomer().getEmail().equalsIgnoreCase(email))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Account was not found for this customer."));
    }

    public BankAccount findAccountByNumber(String accountNumber) {
        return accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Account was not found."));
    }

    public Map<Long, BankAccount> lockAccounts(Collection<Long> accountIds) {
        List<Long> orderedIds = accountIds.stream().distinct().sorted().toList();
        List<BankAccount> locked = accountRepository.lockAllByIds(orderedIds);
        if (locked.size() != orderedIds.size()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "An account involved in this operation was not found.");
        }
        return locked.stream().collect(Collectors.toMap(BankAccount::getId, Function.identity()));
    }

    public void requireActive(BankAccount account) {
        if (account.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new ApiException(HttpStatus.CONFLICT, "Account " + account.getAccountNumber() + " is not active.");
        }
    }

    public void validateAmount(BigDecimal amount, BigDecimal maximum, String label) {
        if (amount == null || amount.signum() <= 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Amount must be greater than zero.");
        }
        if (amount.scale() > 2) throw new ApiException(HttpStatus.BAD_REQUEST, "Amount cannot have more than two decimal places.");
        if (amount.compareTo(maximum) > 0) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, label + " exceeds the configured limit of " + maximum + ".");
        }
    }

    public void requireSufficientBalance(BankAccount account, BigDecimal amount) {
        if (account.getBalance().compareTo(amount) < 0) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Insufficient available balance.");
        }
    }

    public void requireDailyLimit(BankAccount account, BigDecimal amount) {
        Instant startOfUtcDay = LocalDate.now(ZoneOffset.UTC).atStartOfDay().toInstant(ZoneOffset.UTC);
        BigDecimal used = ledgerRepository.sumDebitsSince(account.getId(), startOfUtcDay);
        if (used.add(amount).compareTo(dailyDebitLimit) > 0) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Daily debit limit exceeded.");
        }
    }

    public void requireBillLimit(BigDecimal amount) { validateAmount(amount, billPaymentLimit, "Bill payment"); }
    public void requireTransferLimit(BigDecimal amount) { validateAmount(amount, transferSingleLimit, "Transfer"); }
    public void requireInvestmentLimit(BigDecimal amount) { validateAmount(amount, investmentLimit, "Investment"); }
    public BigDecimal getDailyDebitLimit() { return dailyDebitLimit; }
}