package com.bankease.otp;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import com.bankease.exception.ApiException;

@Component
public class SensitiveActionOtpGuard {
    private final OtpSimulationService otpService;
    private final boolean required;

    public SensitiveActionOtpGuard(OtpSimulationService otpService,
                                   @Value("${app.otp.required:false}") boolean required) {
        this.otpService = otpService;
        this.required = required;
    }

    public void consumeIfRequired(String email) {
        if (required && !otpService.consumeVerification(email)) {
            throw new ApiException(HttpStatus.PRECONDITION_REQUIRED,
                    "Verify a development OTP in Profile & Security before this sensitive action.");
        }
    }
}