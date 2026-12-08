package com.bankease.transaction;

import com.bankease.account.BankAccount;
import com.bankease.account.BankAccountRepository;
import com.bankease.exception.ApiException;
import com.bankease.transaction.dto.TransactionResponse;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountStatementService {
    private final BankAccountRepository accountRepository;
    private final LedgerEntryRepository ledgerRepository;

    public AccountStatementService(BankAccountRepository accountRepository, LedgerEntryRepository ledgerRepository) {
        this.accountRepository = accountRepository;
        this.ledgerRepository = ledgerRepository;
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> statement(String email, String accountNumber, LocalDate from, LocalDate to) {
        BankAccount account = accountRepository.findByAccountNumberAndCustomer_EmailIgnoreCase(accountNumber, email)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Account was not found for this customer."));
        LocalDate end = to == null ? LocalDate.now(ZoneOffset.UTC) : to;
        LocalDate start = from == null ? end.minusDays(30) : from;
        if (start.isAfter(end)) throw new ApiException(HttpStatus.BAD_REQUEST, "Statement start date must not follow end date.");
        if (start.isBefore(end.minusYears(1))) throw new ApiException(HttpStatus.BAD_REQUEST, "Statement range cannot exceed one year.");
        return ledgerRepository.findStatement(account.getId(), start.atStartOfDay().toInstant(ZoneOffset.UTC),
                        end.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC))
                .stream().map(TransactionResponse::from).toList();
    }

    public String statementCsv(String email, String accountNumber, LocalDate from, LocalDate to) {
        List<TransactionResponse> rows = statement(email, accountNumber, from, to);
        StringBuilder csv = new StringBuilder("reference,kind,direction,amount,balanceAfter,description,createdAt\r\n");
        for (TransactionResponse row : rows) {
            csv.append(escape(row.reference())).append(',').append(row.kind()).append(',').append(row.direction())
                    .append(',').append(row.amount()).append(',').append(row.balanceAfter()).append(',')
                    .append(escape(row.description())).append(',').append(row.createdAt()).append("\r\n");
        }
        return csv.toString();
    }

    private String escape(String value) { return "\"" + value.replace("\"", "\"\"") + "\""; }
}