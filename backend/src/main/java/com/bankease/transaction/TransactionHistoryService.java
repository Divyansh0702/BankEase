package com.bankease.transaction;

import com.bankease.exception.ApiException;
import com.bankease.transaction.dto.TransactionResponse;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TransactionHistoryService {
    private final LedgerEntryRepository ledgerRepository;
    public TransactionHistoryService(LedgerEntryRepository ledgerRepository) { this.ledgerRepository = ledgerRepository; }

    @Transactional(readOnly = true)
    public List<TransactionResponse> list(String email) {
        return ledgerRepository.findTop100ByAccount_Customer_EmailIgnoreCaseOrderByCreatedAtDesc(email)
                .stream().map(TransactionResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> get(String email, String reference) {
        List<TransactionResponse> results = ledgerRepository
                .findAllByReferenceAndAccount_Customer_EmailIgnoreCaseOrderByCreatedAtDesc(reference, email)
                .stream().map(TransactionResponse::from).toList();
        if (results.isEmpty()) throw new ApiException(HttpStatus.NOT_FOUND, "Transaction was not found.");
        return results;
    }
}