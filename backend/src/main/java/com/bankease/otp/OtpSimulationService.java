package com.bankease.otp;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

@Service
public class OtpSimulationService {
    private record OtpEntry(String code, Instant expiresAt) {}

    private final ConcurrentHashMap<String, OtpEntry> codesByEmail = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Instant> verifiedUntilByEmail = new ConcurrentHashMap<>();
    private final SecureRandom secureRandom = new SecureRandom();

    public String issue(String email) {
        String code = "%06d".formatted(secureRandom.nextInt(1_000_000));
        verifiedUntilByEmail.remove(email);
        codesByEmail.put(email, new OtpEntry(code, Instant.now().plusSeconds(300)));
        return code;
    }

    public boolean verify(String email, String code) {
        OtpEntry entry = codesByEmail.get(email);
        if (entry == null || Instant.now().isAfter(entry.expiresAt())) return false;
        if (!entry.code().equals(code)) return false;
        codesByEmail.remove(email, entry);
        verifiedUntilByEmail.put(email, Instant.now().plusSeconds(300));
        return true;
    }

    public boolean consumeVerification(String email) {
        Instant expiresAt = verifiedUntilByEmail.get(email);
        if (expiresAt == null || !expiresAt.isAfter(Instant.now())) {
            verifiedUntilByEmail.remove(email, expiresAt);
            return false;
        }
        return verifiedUntilByEmail.remove(email, expiresAt);
    }
}