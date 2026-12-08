package com.bankease.otp;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.security.Principal;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Profile("dev")
@RestController
@RequestMapping("/api/security/otp")
public class OtpSimulationController {
    private final OtpSimulationService otpService;

    public OtpSimulationController(OtpSimulationService otpService) {
        this.otpService = otpService;
    }

    @PostMapping
    DevelopmentOtpResponse issue(Principal principal) {
        return new DevelopmentOtpResponse("DEVELOPMENT SIMULATION ONLY. No message was sent.", otpService.issue(principal.getName()));
    }

    @PostMapping("/verify")
    OtpVerificationResponse verify(Principal principal, @Valid @RequestBody VerifyOtpRequest request) {
        return new OtpVerificationResponse(otpService.verify(principal.getName(), request.code()));
    }

    record DevelopmentOtpResponse(String notice, String verificationCode) {}
    record OtpVerificationResponse(boolean verified) {}
    record VerifyOtpRequest(@NotBlank @Pattern(regexp = "^[0-9]{6}$") String code) {}
}