package com.bankease.billing;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bankease.account.BankAccount;
import com.bankease.audit.AuditService;
import com.bankease.billing.dto.BillPaymentRequest;
import com.bankease.billing.dto.BillPaymentResponse;
import com.bankease.customer.Customer;
import com.bankease.exception.ApiException;
import com.bankease.otp.SensitiveActionOtpGuard;
import com.bankease.security.IdempotencyRecord;
import com.bankease.security.IdempotencyRecordRepository;
import com.bankease.transaction.FinancialOperations;
import com.bankease.transaction.LedgerDirection;
import com.bankease.transaction.LedgerEntry;
import com.bankease.transaction.LedgerEntryRepository;
import com.bankease.transaction.LedgerKind;
import com.bankease.transaction.ReferenceGenerator;

@Service
public class BillPaymentService {
    private final FinancialOperations operations;
    private final BillPaymentRepository paymentRepository;
    private final IdempotencyRecordRepository idempotencyRepository;
    private final LedgerEntryRepository ledgerRepository;
    private final AuditService auditService;
    private final ReferenceGenerator references;
    private final SensitiveActionOtpGuard otpGuard;

    public BillPaymentService(FinancialOperations operations, BillPaymentRepository paymentRepository,
            IdempotencyRecordRepository idempotencyRepository, LedgerEntryRepository ledgerRepository,
            AuditService auditService, ReferenceGenerator references, SensitiveActionOtpGuard otpGuard) {
        this.operations = operations;
        this.paymentRepository = paymentRepository;
        this.idempotencyRepository = idempotencyRepository;
        this.ledgerRepository = ledgerRepository;
        this.auditService = auditService;
        this.references = references;
        this.otpGuard = otpGuard;
    }

    @Transactional
    public BillPaymentResponse pay(String email, String idempotencyKey, BillPaymentRequest request) {
        if (idempotencyKey == null || idempotencyKey.length() < 8 || idempotencyKey.length() > 100) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Idempotency-Key must contain 8 to 100 characters.");
        }
        Customer customer = operations.lockCustomer(email);
        var existing = idempotencyRepository.findByCustomer_IdAndIdempotencyKey(customer.getId(), idempotencyKey);
        if (existing.isPresent()) {
            if (!existing.get().getOperation().equals("BILL_PAYMENT")) {
                throw new ApiException(HttpStatus.CONFLICT, "Idempotency key was already used for another operation.");
            }
            return paymentRepository.findByReference(existing.get().getResourceReference())
                    .map(BillPaymentResponse::from)
                    .orElseThrow(() -> new ApiException(HttpStatus.CONFLICT, "The prior payment record is unavailable."));
        }

        BankAccount candidate = operations.findOwnedAccount(email, request.accountNumber());
        BankAccount account = operations.lockAccounts(List.of(candidate.getId())).get(candidate.getId());
        operations.requireActive(account);
        operations.requireBillLimit(request.amount());
        operations.requireDailyLimit(account, request.amount());
        operations.requireSufficientBalance(account, request.amount());

        otpGuard.consumeIfRequired(email);
        String reference = references.next("BILL");
        BillPayment payment = paymentRepository.save(new BillPayment(reference, customer, account, request.category(),
                request.billReference().trim(), request.amount(), idempotencyKey));
        account.debit(request.amount());
        ledgerRepository.save(new LedgerEntry(account, reference, LedgerKind.BILL_PAYMENT, LedgerDirection.DEBIT,
                request.amount(), account.getBalance(), request.category() + " bill payment"));
        auditService.record(email, "BILL_PAYMENT_SIMULATED", "BILL_PAYMENT", reference,
                "category=" + request.category() + "; amount=" + request.amount());
        idempotencyRepository.save(new IdempotencyRecord(customer, idempotencyKey, "BILL_PAYMENT", reference));
        return BillPaymentResponse.from(payment);
    }

    @Transactional(readOnly = true)
    public List<BillPaymentResponse> list(String email) {
        return paymentRepository.findTop100ByCustomer_EmailIgnoreCaseOrderByCreatedAtDesc(email)
                .stream().map(BillPaymentResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public BillPaymentResponse receipt(String email, String reference) {
        return paymentRepository.findByReferenceAndCustomer_EmailIgnoreCase(reference, email)
                .map(BillPaymentResponse::from)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payment receipt was not found."));
    }
}