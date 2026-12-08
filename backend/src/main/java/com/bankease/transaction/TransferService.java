package com.bankease.transaction;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bankease.account.BankAccount;
import com.bankease.audit.AuditService;
import com.bankease.beneficiary.Beneficiary;
import com.bankease.beneficiary.BeneficiaryRepository;
import com.bankease.customer.Customer;
import com.bankease.exception.ApiException;
import com.bankease.otp.SensitiveActionOtpGuard;
import com.bankease.security.IdempotencyRecord;
import com.bankease.security.IdempotencyRecordRepository;
import com.bankease.transaction.dto.TransferRequest;
import com.bankease.transaction.dto.TransferResponse;

@Service
public class TransferService {
    private final FinancialOperations operations;
    private final BeneficiaryRepository beneficiaryRepository;
    private final BankTransferRepository transferRepository;
    private final LedgerEntryRepository ledgerRepository;
    private final IdempotencyRecordRepository idempotencyRepository;
    private final AuditService auditService;
    private final ReferenceGenerator references;
    private final SensitiveActionOtpGuard otpGuard;

    public TransferService(FinancialOperations operations, BeneficiaryRepository beneficiaryRepository,
            BankTransferRepository transferRepository, LedgerEntryRepository ledgerRepository,
            IdempotencyRecordRepository idempotencyRepository, AuditService auditService,
            ReferenceGenerator references, SensitiveActionOtpGuard otpGuard) {
        this.operations = operations;
        this.beneficiaryRepository = beneficiaryRepository;
        this.transferRepository = transferRepository;
        this.ledgerRepository = ledgerRepository;
        this.idempotencyRepository = idempotencyRepository;
        this.auditService = auditService;
        this.references = references;
        this.otpGuard = otpGuard;
    }

    @Transactional
    public TransferResponse create(String email, String idempotencyKey, TransferRequest request) {
        validateKey(idempotencyKey);
        Customer customer = operations.lockCustomer(email);
        var existing = idempotencyRepository.findByCustomer_IdAndIdempotencyKey(customer.getId(), idempotencyKey);
        if (existing.isPresent()) {
            if (!existing.get().getOperation().equals("TRANSFER")) {
                throw new ApiException(HttpStatus.CONFLICT, "Idempotency key was already used for another operation.");
            }
            return transferRepository.findByReference(existing.get().getResourceReference())
                    .map(TransferResponse::from)
                    .orElseThrow(() -> new ApiException(HttpStatus.CONFLICT, "The prior transfer record is unavailable."));
        }

        Beneficiary beneficiary = beneficiaryRepository.findByIdAndCustomer_EmailIgnoreCase(request.beneficiaryId(), email)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Beneficiary was not found."));
        BankAccount senderCandidate = operations.findOwnedAccount(email, request.senderAccountNumber());
        BankAccount recipientCandidate = beneficiary.getAccount();
        if (senderCandidate.getId().equals(recipientCandidate.getId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Sender and beneficiary accounts must be different.");
        }

        Map<Long, BankAccount> locked = operations.lockAccounts(List.of(senderCandidate.getId(), recipientCandidate.getId()));
        BankAccount sender = locked.get(senderCandidate.getId());
        BankAccount recipient = locked.get(recipientCandidate.getId());
        operations.requireActive(sender);
        operations.requireActive(recipient);
        operations.requireTransferLimit(request.amount());
        operations.requireSufficientBalance(sender, request.amount());

        boolean scheduled = request.type() == TransactionType.SCHEDULED;
        if (scheduled) {
            if (request.scheduledFor() == null || !request.scheduledFor().isAfter(Instant.now())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Scheduled transfer time must be in the future.");
            }
        } else {
            operations.requireDailyLimit(sender, request.amount());
        }

        otpGuard.consumeIfRequired(email);
        String reference = references.next("TRF");
        TransactionStatus status = scheduled ? TransactionStatus.SCHEDULED : TransactionStatus.COMPLETED;
        BankTransfer transfer = transferRepository.save(new BankTransfer(reference, customer, sender, recipient,
                request.amount(), request.type(), status, normalizeRemarks(request.remarks()),
                scheduled ? request.scheduledFor() : null, idempotencyKey));

        if (!scheduled) {
            sender.debit(request.amount());
            recipient.credit(request.amount());
            ledgerRepository.save(new LedgerEntry(sender, reference, LedgerKind.TRANSFER, LedgerDirection.DEBIT,
                    request.amount(), sender.getBalance(), "Transfer to " + mask(recipient.getAccountNumber())));
            ledgerRepository.save(new LedgerEntry(recipient, reference, LedgerKind.TRANSFER, LedgerDirection.CREDIT,
                    request.amount(), recipient.getBalance(), "Transfer received"));
        }
        auditService.record(email, scheduled ? "TRANSFER_SCHEDULED_SIMULATED" : "TRANSFER_COMPLETED",
                "TRANSFER", reference, "amount=" + request.amount() + "; status=" + status);
        idempotencyRepository.save(new IdempotencyRecord(customer, idempotencyKey, "TRANSFER", reference));
        return TransferResponse.from(transfer);
    }

    @Transactional(readOnly = true)
    public List<TransferResponse> list(String email) {
        return transferRepository.findTop100ByCustomer_EmailIgnoreCaseOrderByCreatedAtDesc(email)
                .stream().map(TransferResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public TransferResponse get(String email, String reference) {
        return transferRepository.findByReference(reference)
                .filter(transfer -> transfer.getCustomer().getEmail().equalsIgnoreCase(email))
                .map(TransferResponse::from)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Transfer was not found."));
    }

    private void validateKey(String key) {
        if (key == null || key.length() < 8 || key.length() > 100) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Idempotency-Key must contain 8 to 100 characters.");
        }
    }

    private String normalizeRemarks(String remarks) {
        return remarks == null || remarks.isBlank() ? "BankEase transfer" : remarks.trim();
    }

    private String mask(String accountNumber) { return "••••" + accountNumber.substring(accountNumber.length() - 4); }
}