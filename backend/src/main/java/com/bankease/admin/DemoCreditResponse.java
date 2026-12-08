package com.bankease.admin;

import java.math.BigDecimal;

public record DemoCreditResponse(String reference, String accountNumber, BigDecimal creditedAmount,
                                 BigDecimal balanceAfter, boolean simulated) {}