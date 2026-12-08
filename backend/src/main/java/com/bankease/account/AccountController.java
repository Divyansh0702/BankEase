package com.bankease.account;

import com.bankease.account.dto.AccountResponse;
import com.bankease.transaction.AccountStatementService;
import com.bankease.transaction.dto.TransactionResponse;
import java.security.Principal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {
    private final AccountService accountService;
    private final AccountStatementService statementService;

    public AccountController(AccountService accountService, AccountStatementService statementService) {
        this.accountService = accountService;
        this.statementService = statementService;
    }

    @GetMapping("/me")
    List<AccountResponse> myAccounts(Principal principal) {
        return accountService.findForCustomer(principal.getName()).stream().map(AccountResponse::from).toList();
    }

    @GetMapping("/me/statement")
    List<TransactionResponse> statement(Principal principal,
            @RequestParam String accountNumber,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return statementService.statement(principal.getName(), accountNumber, from, to);
    }

    @GetMapping(value = "/me/statement.csv", produces = "text/csv")
    ResponseEntity<String> statementCsv(Principal principal,
            @RequestParam String accountNumber,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        String csv = statementService.statementCsv(principal.getName(), accountNumber, from, to);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=bankease-statement.csv")
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .body(csv);
    }
}