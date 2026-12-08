package com.bankease.investment;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bankease.account.BankAccount;
import com.bankease.audit.AuditService;
import com.bankease.customer.Customer;
import com.bankease.exception.ApiException;
import com.bankease.investment.dto.InvestmentProductResponse;
import com.bankease.investment.dto.InvestmentRequest;
import com.bankease.investment.dto.InvestmentResponse;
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
public class InvestmentService {
    private static final MathContext MATH = MathContext.DECIMAL128;
    private static final BigDecimal FD_RATE = new BigDecimal("6.500");
    private static final BigDecimal RD_RATE = new BigDecimal("6.000");
    private final FinancialOperations operations;
    private final InvestmentRepository investmentRepository;
    private final IdempotencyRecordRepository idempotencyRepository;
    private final LedgerEntryRepository ledgerRepository;
    private final AuditService auditService;
    private final ReferenceGenerator references;
    private final SensitiveActionOtpGuard otpGuard;

    public InvestmentService(FinancialOperations operations, InvestmentRepository investmentRepository,
            IdempotencyRecordRepository idempotencyRepository, LedgerEntryRepository ledgerRepository,
            AuditService auditService, ReferenceGenerator references, SensitiveActionOtpGuard otpGuard) {
        this.operations = operations;
        this.investmentRepository = investmentRepository;
        this.idempotencyRepository = idempotencyRepository;
        this.ledgerRepository = ledgerRepository;
        this.auditService = auditService;
        this.references = references;
        this.otpGuard = otpGuard;
    }

    public List<InvestmentProductResponse> products() {
        return List.of(
                new InvestmentProductResponse(InvestmentType.FIXED_DEPOSIT.name(), FD_RATE,
                        List.of(3, 6, 12, 24, 36, 60), "P * (1 + annualRate / 4) ^ (4 * years), quarterly compounding"),
                new InvestmentProductResponse(InvestmentType.RECURRING_DEPOSIT.name(), RD_RATE,
                        List.of(6, 12, 24, 36), "monthlyContribution * (((1 + annualRate / 12) ^ months - 1) / (annualRate / 12))"));
    }

    @Transactional
    public InvestmentResponse create(String email, String idempotencyKey, InvestmentRequest request) {
        if (idempotencyKey == null || idempotencyKey.length() < 8 || idempotencyKey.length() > 100) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Idempotency-Key must contain 8 to 100 characters.");
        }
        Customer customer = operations.lockCustomer(email);
        var existing = idempotencyRepository.findByCustomer_IdAndIdempotencyKey(customer.getId(), idempotencyKey);
        if (existing.isPresent()) {
            if (!existing.get().getOperation().equals("INVESTMENT")) {
                throw new ApiException(HttpStatus.CONFLICT, "Idempotency key was already used for another operation.");
            }
            Long investmentId;
            try { investmentId = Long.valueOf(existing.get().getResourceReference()); }
            catch (NumberFormatException exception) { throw new ApiException(HttpStatus.CONFLICT, "The prior investment record is unavailable."); }
            return investmentRepository.findById(investmentId).map(InvestmentResponse::from)
                    .orElseThrow(() -> new ApiException(HttpStatus.CONFLICT, "The prior investment record is unavailable."));
        }

        BigDecimal annualRate = request.type() == InvestmentType.FIXED_DEPOSIT ? FD_RATE : RD_RATE;
        validateTenure(request.type(), request.tenureMonths());
        BigDecimal investedAmount = request.type() == InvestmentType.FIXED_DEPOSIT
                ? request.amount() : request.amount().multiply(BigDecimal.valueOf(request.tenureMonths()));
        operations.requireInvestmentLimit(investedAmount);
        BankAccount candidate = operations.findOwnedAccount(email, request.accountNumber());
        BankAccount account = operations.lockAccounts(List.of(candidate.getId())).get(candidate.getId());
        operations.requireActive(account);
        operations.requireSufficientBalance(account, investedAmount);
        operations.requireDailyLimit(account, investedAmount);

        otpGuard.consumeIfRequired(email);
        BigDecimal maturity = maturity(request.type(), request.amount(), annualRate, request.tenureMonths());
        String reference = references.next("INV");
        Investment investment = investmentRepository.save(new Investment(reference, customer, account, request.type(),
                investedAmount, request.type() == InvestmentType.RECURRING_DEPOSIT ? request.amount() : null,
                annualRate, request.tenureMonths(), maturity, Instant.now().plus(request.tenureMonths() * 30L, ChronoUnit.DAYS)));
        account.debit(investedAmount);
        ledgerRepository.save(new LedgerEntry(account, reference, LedgerKind.INVESTMENT, LedgerDirection.DEBIT,
                investedAmount, account.getBalance(), request.type().name().replace('_', ' ') + " opened (simulated)"));
        auditService.record(email, "INVESTMENT_CREATED_SIMULATED", "INVESTMENT", reference,
                "type=" + request.type() + "; amount=" + investedAmount);
        idempotencyRepository.save(new IdempotencyRecord(customer, idempotencyKey, "INVESTMENT", investment.getId().toString()));
        return InvestmentResponse.from(investment);
    }

    @Transactional(readOnly = true)
    public List<InvestmentResponse> list(String email) {
        return investmentRepository.findTop100ByCustomer_EmailIgnoreCaseOrderByCreatedAtDesc(email)
                .stream().map(InvestmentResponse::from).toList();
    }

    private void validateTenure(InvestmentType type, int months) {
        List<Integer> allowed = type == InvestmentType.FIXED_DEPOSIT ? List.of(3, 6, 12, 24, 36, 60) : List.of(6, 12, 24, 36);
        if (!allowed.contains(months)) throw new ApiException(HttpStatus.BAD_REQUEST, "Tenure is not offered for this simulated product.");
    }

    private BigDecimal maturity(InvestmentType type, BigDecimal amount, BigDecimal annualRate, int months) {
        if (type == InvestmentType.FIXED_DEPOSIT) {
            BigDecimal quarterlyRate = annualRate.divide(new BigDecimal("400"), MATH);
            int quarters = months / 3;
            return amount.multiply(BigDecimal.ONE.add(quarterlyRate, MATH).pow(quarters, MATH), MATH)
                    .setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal monthlyRate = annualRate.divide(new BigDecimal("1200"), MATH);
        BigDecimal factor = BigDecimal.ONE.add(monthlyRate, MATH).pow(months, MATH);
        return amount.multiply(factor.subtract(BigDecimal.ONE, MATH), MATH)
                .divide(monthlyRate, MATH).setScale(2, RoundingMode.HALF_UP);
    }
}