package com.bankease.customer;

import com.bankease.customer.dto.CustomerResponse;
import com.bankease.customer.dto.PasswordChangeRequest;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/customers/me")
public class CustomerProfileController {
    private final CustomerService service;
    public CustomerProfileController(CustomerService service) { this.service = service; }

    @GetMapping
    CustomerResponse profile(Principal principal) { return service.profile(principal.getName()); }

    @PutMapping("/password")
    Map<String, String> changePassword(Principal principal, @Valid @RequestBody PasswordChangeRequest request) {
        service.changePassword(principal.getName(), request);
        return Map.of("message", "Password updated.");
    }
}