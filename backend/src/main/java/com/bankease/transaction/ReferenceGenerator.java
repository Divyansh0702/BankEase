package com.bankease.transaction;

import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class ReferenceGenerator {
    public String next(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().replace("-", "").substring(0, 24).toUpperCase();
    }
}