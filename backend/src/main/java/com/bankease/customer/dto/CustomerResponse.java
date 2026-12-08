package com.bankease.customer.dto;

import com.bankease.customer.Customer;
import com.bankease.customer.CustomerRole;
import com.bankease.customer.CustomerStatus;
import java.time.Instant;

public record CustomerResponse(Long id, String name, String email, String phone, CustomerRole role,
                               CustomerStatus status, Instant createdAt) {
    public static CustomerResponse from(Customer customer) {
        return new CustomerResponse(customer.getId(), customer.getName(), customer.getEmail(), customer.getPhone(),
                customer.getRole(), customer.getStatus(), customer.getCreatedAt());
    }
}