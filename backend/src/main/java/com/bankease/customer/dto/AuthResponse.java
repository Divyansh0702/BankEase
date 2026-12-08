package com.bankease.customer.dto;

import com.bankease.account.dto.AccountResponse;

public record AuthResponse(String token, String tokenType, CustomerResponse customer, AccountResponse account) {}