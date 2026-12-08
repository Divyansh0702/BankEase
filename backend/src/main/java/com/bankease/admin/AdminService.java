package com.bankease.admin;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bankease.account.BankAccountRepository;
import com.bankease.audit.AuditEventRepository;
import com.bankease.audit.dto.AuditEventResponse;
import com.bankease.billing.BillPaymentRepository;
import com.bankease.billing.dto.BillPaymentResponse;
import com.bankease.customer.CustomerRepository;
import com.bankease.customer.dto.CustomerResponse;
import com.bankease.exception.ApiException;
import com.bankease.loan.LoanApplicationRepository;
import com.bankease.loan.LoanStatus;
import com.bankease.otp.SensitiveActionOtpGuard;
import com.bankease.security.IdempotencyRecord;
import com.bankease.security.IdempotencyRecordRepository;
import com.bankease.transaction.BankTransferRepository;
import com.bankease.transaction.FinancialOperations;
import com.bankease.transaction.LedgerDirection;
import com.bankease.transaction.LedgerEntry;
import com.bankease.transaction.LedgerEntryRepository;
import com.bankease.transaction.LedgerKind;
import com.bankease.transaction.ReferenceGenerator;
import com.bankease.transaction.dto.TransferResponse;

@Service
public class AdminService {
    private final CustomerRepository customerRepository;
    private final BankAccountRepository accountRepository;
    private final BankTransferRepository transferRepository;
    private final BillPaymentRepository billRepository;
    private final LoanApplicationRepository loanRepository;
    private final AuditEventRepository auditRepository;
    private final FinancialOperations operations;
    private final LedgerEntryRepository ledgerRepository;
    private final IdempotencyRecordRepository idempotencyRepository;
    private final ReferenceGenerator references;
    private final com.bankease.audit.AuditService auditService;
    private final BigDecimal demoCreditLimit;
    private final SensitiveActionOtpGuard otpGuard;

    public AdminService(CustomerRepository customerRepository, BankAccountRepository accountRepository,
            BankTransferRepository transferRepository, BillPaymentRepository billRepository,
            LoanApplicationRepository loanRepository, AuditEventRepository auditRepository,
            FinancialOperations operations, LedgerEntryRepository ledgerRepository,
            IdempotencyRecordRepository idempotencyRepository, ReferenceGenerator references,
            com.bankease.audit.AuditService auditService,
            SensitiveActionOtpGuard otpGuard,
            @Value("${app.limits.demo-credit:5000.00}") BigDecimal demoCreditLimit) {
        this.customerRepository = customerRepository;
        this.accountRepository = accountRepository;
        this.transferRepository = transferRepository;
        this.billRepository = billRepository;
        this.loanRepository = loanRepository;
        this.auditRepository = auditRepository;
        this.operations = operations;
        this.ledgerRepository = ledgerRepository;
        this.idempotencyRepository = idempotencyRepository;
        this.references = references;
        this.auditService = auditService;
        this.otpGuard = otpGuard;
        this.demoCreditLimit = demoCreditLimit;
    }

    @Transactional(readOnly = true)
    public AdminOverviewResponse overview() {
        return new AdminOverviewResponse(customerRepository.count(), accountRepository.count(), transferRepository.count(),
                billRepository.count(), loanRepository.countByStatus(LoanStatus.PENDING), auditRepository.count());
    }

    @Transactional(readOnly = true)
    public List<CustomerResponse> customers() {
        return customerRepository.findTop100ByOrderByCreatedAtDesc().stream().map(CustomerResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<AdminAccountResponse> accounts() {
        return accountRepository.findTop200ByOrderByCreatedAtDesc().stream().map(AdminAccountResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<TransferResponse> transfers() {
        return transferRepository.findTop100ByOrderByCreatedAtDesc().stream().map(TransferResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<BillPaymentResponse> billPayments() {
        return billRepository.findTop100ByOrderByCreatedAtDesc().stream().map(BillPaymentResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<AuditEventResponse> audit() {
        return auditRepository.findTop200ByOrderByCreatedAtDesc().stream().map(AuditEventResponse::from).toList();
    }

    @Transactional
    public DemoCreditResponse demoCredit(String adminEmail, String key, DemoCreditRequest request) {
        if (key == null || key.length() < 8 || key.length() > 100) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Idempotency-Key must contain 8 to 100 characters.");
        }
        var admin = operations.lockCustomer(adminEmail);
        var existing = idempotencyRepository.findByCustomer_IdAndIdempotencyKey(admin.getId(), key);
        if (existing.isPresent()) {
            if (!existing.get().getOperation().equals("DEMO_CREDIT")) {
                throw new ApiException(HttpStatus.CONFLICT, "Idempotency key was already used for another operation.");
            }
            LedgerEntry entry = ledgerRepository.findFirstByReferenceOrderByIdAsc(existing.get().getResourceReference())
                    .orElseThrow(() -> new ApiException(HttpStatus.CONFLICT, "The prior credit record is unavailable."));
            return new DemoCreditResponse(entry.getReference(), entry.getAccount().getAccountNumber(),
                    entry.getAmount(), entry.getBalanceAfter(), true);
        }
        if (request.amount().compareTo(demoCreditLimit) > 0) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Demo credit exceeds the configured limit.");
        }
        var candidate = operations.findAccountByNumber(request.accountNumber());
        var account = operations.lockAccounts(List.of(candidate.getId())).get(candidate.getId());
        operations.requireActive(account);
        otpGuard.consumeIfRequired(adminEmail);
        String reference = references.next("DEMO");
        account.credit(request.amount());
        LedgerEntry entry = ledgerRepository.save(new LedgerEntry(account, reference, LedgerKind.ADJUSTMENT,
                LedgerDirection.CREDIT, request.amount(), account.getBalance(), "Admin demo funding (simulated)"));
        auditService.record(adminEmail, "DEMO_CREDIT_SIMULATED", "ACCOUNT", account.getAccountNumber(),
                "reference=" + reference + "; amount=" + request.amount());
        idempotencyRepository.save(new IdempotencyRecord(admin, key, "DEMO_CREDIT", reference));
        return new DemoCreditResponse(entry.getReference(), account.getAccountNumber(), entry.getAmount(), entry.getBalanceAfter(), true);
    }
}