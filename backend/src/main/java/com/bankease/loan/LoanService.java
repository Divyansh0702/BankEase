package com.bankease.loan;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bankease.audit.AuditService;
import com.bankease.customer.Customer;
import com.bankease.customer.CustomerRepository;
import com.bankease.exception.ApiException;
import com.bankease.loan.dto.LoanApplicationRequest;
import com.bankease.loan.dto.LoanApplicationResponse;
import com.bankease.loan.dto.LoanDecisionRequest;
import com.bankease.loan.dto.LoanEstimateRequest;
import com.bankease.loan.dto.LoanEstimateResponse;
import com.bankease.loan.dto.LoanProductResponse;
import com.bankease.otp.SensitiveActionOtpGuard;
import com.bankease.transaction.FinancialOperations;
import com.bankease.transaction.ReferenceGenerator;

@Service
public class LoanService {
    private static final MathContext MATH = MathContext.DECIMAL128;
    private final LoanProductRepository productRepository;
    private final LoanApplicationRepository applicationRepository;
    private final CustomerRepository customerRepository;
    private final FinancialOperations operations;
    private final AuditService auditService;
    private final ReferenceGenerator references;
    private final SensitiveActionOtpGuard otpGuard;

    public LoanService(LoanProductRepository productRepository, LoanApplicationRepository applicationRepository,
            CustomerRepository customerRepository, FinancialOperations operations, AuditService auditService,
            ReferenceGenerator references, SensitiveActionOtpGuard otpGuard) {
        this.productRepository = productRepository;
        this.applicationRepository = applicationRepository;
        this.customerRepository = customerRepository;
        this.operations = operations;
        this.auditService = auditService;
        this.references = references;
        this.otpGuard = otpGuard;
    }

    @Transactional(readOnly = true)
    public List<LoanProductResponse> products() {
        return productRepository.findAll().stream().map(LoanProductResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public LoanEstimateResponse estimate(LoanEstimateRequest request) {
        LoanProduct product = product(request.productCode());
        validateTerm(product, request.tenureMonths());
        boolean eligible = request.monthlyIncome().compareTo(product.getMinMonthlyIncome()) >= 0;
        String reason = eligible ? "Illustrative eligibility criteria met." : "Monthly income is below the illustrative product threshold.";
        return new LoanEstimateResponse(product.getCode(), product.getAnnualInterestRate(), request.tenureMonths(),
                emi(request.amount(), product.getAnnualInterestRate(), request.tenureMonths()), eligible, reason, true);
    }

    @Transactional
    public LoanApplicationResponse apply(String email, LoanApplicationRequest request) {
        Customer customer = operations.lockCustomer(email);
        LoanProduct product = product(request.productCode());
        validateTerm(product, request.tenureMonths());
        if (request.monthlyIncome().compareTo(product.getMinMonthlyIncome()) < 0) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Application does not meet the illustrative income threshold.");
        }
        otpGuard.consumeIfRequired(email);
        String reference = references.next("LOAN");
        BigDecimal estimatedEmi = emi(request.amount(), product.getAnnualInterestRate(), request.tenureMonths());
        LoanApplication application = applicationRepository.save(new LoanApplication(reference, customer, product,
                request.amount(), request.tenureMonths(), request.purpose().trim(), estimatedEmi));
        auditService.record(email, "LOAN_APPLICATION_SUBMITTED", "LOAN", reference,
                "product=" + product.getCode() + "; amount=" + request.amount());
        return LoanApplicationResponse.from(application);
    }

    @Transactional(readOnly = true)
    public List<LoanApplicationResponse> mine(String email) {
        return applicationRepository.findTop100ByCustomer_EmailIgnoreCaseOrderByCreatedAtDesc(email)
                .stream().map(LoanApplicationResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<LoanApplicationResponse> allApplications() {
        return applicationRepository.findTop100ByOrderByCreatedAtDesc().stream().map(LoanApplicationResponse::from).toList();
    }

    @Transactional
    public LoanApplicationResponse decide(Long id, String adminEmail, LoanDecisionRequest request) {
        if (request.status() != LoanStatus.APPROVED && request.status() != LoanStatus.REJECTED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Admin decisions must be APPROVED or REJECTED.");
        }
        if (request.status() == LoanStatus.REJECTED && (request.reason() == null || request.reason().isBlank())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "A rejection reason is required.");
        }
        LoanApplication application = applicationRepository.lockById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Loan application was not found."));
        if (application.getStatus() != LoanStatus.PENDING) {
            throw new ApiException(HttpStatus.CONFLICT, "Only pending loan applications can be decided.");
        }
        otpGuard.consumeIfRequired(adminEmail);
        String reason = request.reason() == null ? "Illustrative approval." : request.reason().trim();
        application.decide(request.status(), reason, adminEmail);
        auditService.record(adminEmail, "LOAN_" + request.status().name(), "LOAN", application.getReference(), reason);
        return LoanApplicationResponse.from(application);
    }

    private LoanProduct product(String code) {
        return productRepository.findById(code.toUpperCase())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Loan product was not found."));
    }

    private void validateTerm(LoanProduct product, int months) {
        if (months < product.getMinTenureMonths() || months > product.getMaxTenureMonths()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Tenure is outside the product range.");
        }
    }

    private BigDecimal emi(BigDecimal principal, BigDecimal annualRatePercent, int months) {
        BigDecimal monthlyRate = annualRatePercent.divide(new BigDecimal("1200"), MATH);
        if (monthlyRate.signum() == 0) return principal.divide(BigDecimal.valueOf(months), 2, RoundingMode.HALF_UP);
        BigDecimal factor = BigDecimal.ONE.add(monthlyRate, MATH).pow(months, MATH);
        BigDecimal value = principal.multiply(monthlyRate, MATH).multiply(factor, MATH)
                .divide(factor.subtract(BigDecimal.ONE, MATH), MATH);
        return value.setScale(2, RoundingMode.HALF_UP);
    }
}