package com.bankease.investment.dto;

import java.math.BigDecimal;
import java.util.List;

public record InvestmentProductResponse(String type, BigDecimal annualInterestRate,
                                        List<Integer> availableTenuresMonths, String maturityFormula) {}