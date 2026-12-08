package com.bankease.dashboard;

import com.bankease.account.dto.AccountResponse;
import com.bankease.billing.dto.BillPaymentResponse;
import com.bankease.investment.dto.InvestmentResponse;
import com.bankease.loan.dto.LoanApplicationResponse;
import com.bankease.transaction.dto.TransactionResponse;
import java.math.BigDecimal;
import java.util.List;

public record DashboardSummaryResponse(BigDecimal totalBalance, List<AccountResponse> accounts,
                                       List<TransactionResponse> recentTransactions,
                                       List<BillPaymentResponse> recentBillPayments,
                                       List<LoanApplicationResponse> loanApplications,
                                       List<InvestmentResponse> investments,
                                       String notice) {}