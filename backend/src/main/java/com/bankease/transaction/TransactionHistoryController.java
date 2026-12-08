package com.bankease.transaction;

import com.bankease.transaction.dto.TransactionResponse;
import java.security.Principal;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/transactions")
public class TransactionHistoryController {
    private final TransactionHistoryService service;
    public TransactionHistoryController(TransactionHistoryService service) { this.service = service; }

    @GetMapping
    List<TransactionResponse> list(Principal principal) { return service.list(principal.getName()); }

    @GetMapping("/{reference}")
    List<TransactionResponse> get(Principal principal, @PathVariable String reference) {
        return service.get(principal.getName(), reference);
    }
}