package com.bankease.dashboard;

import com.bankease.account.AccountService;
import com.bankease.account.BankAccount;
import com.bankease.account.dto.AccountResponse;
import com.bankease.billing.BillPaymentRepository;
import com.bankease.billing.dto.BillPaymentResponse;
import com.bankease.investment.InvestmentRepository;
import com.bankease.investment.dto.InvestmentResponse;
import com.bankease.loan.LoanApplicationRepository;
import com.bankease.loan.dto.LoanApplicationResponse;
import com.bankease.transaction.LedgerEntryRepository;
import com.bankease.transaction.dto.TransactionResponse;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardService {
    private final AccountService accountService;
    private final LedgerEntryRepository ledgerRepository;
    private final BillPaymentRepository billRepository;
    private final LoanApplicationRepository loanRepository;
    private final InvestmentRepository investmentRepository;

    public DashboardService(AccountService accountService, LedgerEntryRepository ledgerRepository,
            BillPaymentRepository billRepository, LoanApplicationRepository loanRepository,
            InvestmentRepository investmentRepository) {
        this.accountService = accountService;
        this.ledgerRepository = ledgerRepository;
        this.billRepository = billRepository;
        this.loanRepository = loanRepository;
        this.investmentRepository = investmentRepository;
    }

    @Transactional(readOnly = true)
    public DashboardSummaryResponse summary(String email) {
        List<BankAccount> accounts = accountService.findForCustomer(email);
        BigDecimal total = accounts.stream().map(BankAccount::getBalance).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new DashboardSummaryResponse(total, accounts.stream().map(AccountResponse::from).toList(),
                ledgerRepository.findTop100ByAccount_Customer_EmailIgnoreCaseOrderByCreatedAtDesc(email)
                        .stream().limit(8).map(TransactionResponse::from).toList(),
                billRepository.findTop100ByCustomer_EmailIgnoreCaseOrderByCreatedAtDesc(email)
                        .stream().limit(5).map(BillPaymentResponse::from).toList(),
                loanRepository.findTop100ByCustomer_EmailIgnoreCaseOrderByCreatedAtDesc(email)
                        .stream().limit(5).map(LoanApplicationResponse::from).toList(),
                investmentRepository.findTop100ByCustomer_EmailIgnoreCaseOrderByCreatedAtDesc(email)
                        .stream().limit(5).map(InvestmentResponse::from).toList(),
                "Money movement and service records in this application are simulated.");
    }
}