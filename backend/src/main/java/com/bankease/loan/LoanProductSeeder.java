package com.bankease.loan;

import java.math.BigDecimal;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class LoanProductSeeder {
    @Bean
    ApplicationRunner seedLoanProducts(LoanProductRepository repository) {
        return arguments -> {
            if (repository.count() == 0) {
                repository.save(new LoanProduct("PERSONAL", "Personal loan", new BigDecimal("11.500"),
                        6, 60, new BigDecimal("2500.00"), "Illustrative minimum monthly income: 2,500."));
                repository.save(new LoanProduct("HOME", "Home loan", new BigDecimal("7.250"),
                        60, 360, new BigDecimal("4000.00"), "Illustrative minimum monthly income: 4,000."));
                repository.save(new LoanProduct("EDUCATION", "Education loan", new BigDecimal("8.500"),
                        12, 120, new BigDecimal("2000.00"), "Illustrative minimum monthly income: 2,000."));
            }
        };
    }
}