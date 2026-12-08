package com.bankease.admin;

public record AdminOverviewResponse(long customers, long accounts, long transfers,
                                    long billPayments, long pendingLoans, long auditEvents) {}