package com.bankease.customer;

import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bankease.account.AccountService;
import com.bankease.account.BankAccount;
import com.bankease.customer.dto.AuthResponse;
import com.bankease.customer.dto.CustomerResponse;
import com.bankease.customer.dto.LoginRequest;
import com.bankease.customer.dto.PasswordChangeRequest;
import com.bankease.customer.dto.RegisterRequest;
import com.bankease.exception.ApiException;
import com.bankease.otp.SensitiveActionOtpGuard;
import com.bankease.security.JwtService;

@Service
public class CustomerService {
    private final CustomerRepository customerRepository;
    private final AccountService accountService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final SensitiveActionOtpGuard otpGuard;

    public CustomerService(CustomerRepository customerRepository, AccountService accountService,
                           PasswordEncoder passwordEncoder, JwtService jwtService, SensitiveActionOtpGuard otpGuard) {
        this.customerRepository = customerRepository;
        this.accountService = accountService;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.otpGuard = otpGuard;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (customerRepository.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists.");
        }
        Customer customer = new Customer();
        customer.setName(request.name().trim());
        customer.setEmail(email);
        customer.setPhone(request.phone().trim());
        customer.setPassword(passwordEncoder.encode(request.password()));
        customer.setRole(CustomerRole.CUSTOMER);
        customer.setStatus(CustomerStatus.ACTIVE);
        customer = customerRepository.save(customer);
        BankAccount account = accountService.createDefaultAccount(customer);
        return authResponse(customer, account);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        Customer customer = customerRepository.findByEmailIgnoreCase(request.email().trim())
                .filter(candidate -> passwordEncoder.matches(request.password(), candidate.getPassword()))
                .filter(candidate -> candidate.getStatus() == CustomerStatus.ACTIVE)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Email or password is incorrect."));
        BankAccount account = accountService.findForCustomer(customer.getEmail()).stream().findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "No account is available for this customer."));
        return authResponse(customer, account);
    }

    @Transactional(readOnly = true)
    public CustomerResponse profile(String email) {
        return customerRepository.findByEmailIgnoreCase(email).map(CustomerResponse::from)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Customer profile was not found."));
    }

    @Transactional
    public void changePassword(String email, PasswordChangeRequest request) {
        Customer customer = customerRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Customer profile was not found."));
        if (!passwordEncoder.matches(request.currentPassword(), customer.getPassword())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Current password is incorrect.");
        }
        if (passwordEncoder.matches(request.newPassword(), customer.getPassword())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "New password must differ from the current password.");
        }
        otpGuard.consumeIfRequired(email);
        customer.setPassword(passwordEncoder.encode(request.newPassword()));
    }

    private AuthResponse authResponse(Customer customer, BankAccount account) {
        return new AuthResponse(jwtService.generateToken(customer.getEmail()), "Bearer",
                CustomerResponse.from(customer), com.bankease.account.dto.AccountResponse.from(account));
    }
}