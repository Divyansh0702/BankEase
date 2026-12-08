package com.bankease;

import java.util.Base64;

import static org.hamcrest.Matchers.matchesPattern;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.bankease.customer.CustomerRepository;
import com.bankease.account.AccountService;
import com.bankease.account.BankAccountRepository;
import com.bankease.transaction.LedgerDirection;
import com.bankease.transaction.LedgerEntryRepository;
import com.bankease.transaction.LedgerKind;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:bankease;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "app.account.initial-balance=10000.00"
})
@AutoConfigureMockMvc
class AuthFlowIntegrationTest {
    private static final String TEST_SECRET = Base64.getEncoder().encodeToString(new byte[32]);

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired CustomerRepository customerRepository;
        @Autowired BankAccountRepository accountRepository;
        @Autowired AccountService accountService;
        @Autowired LedgerEntryRepository ledgerRepository;
    @Autowired PasswordEncoder passwordEncoder;

    @DynamicPropertySource
    static void jwtProperties(DynamicPropertyRegistry registry) {
        registry.add("app.jwt.secret", () -> TEST_SECRET);
    }

    @Test
    void registrationPersistsHashedCustomerAndCreatesProtectedAccount() throws Exception {
        String password = "BankEase-demo-2026!";
        MvcResult registration = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Jordan Rivers","email":"jordan@example.test","phone":"+1 555 010 2040","password":"%s"}
                                """.formatted(password)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customer.password").doesNotExist())
                .andExpect(jsonPath("$.account.balance").value(10000))
                .andExpect(jsonPath("$.account.accountNumber", matchesPattern("[0-9]{12}")))
                .andReturn();

        String email = "jordan@example.test";
        var savedCustomer = customerRepository.findByEmailIgnoreCase(email).orElseThrow();
        org.junit.jupiter.api.Assertions.assertNotEquals(password, savedCustomer.getPassword());
        org.junit.jupiter.api.Assertions.assertTrue(passwordEncoder.matches(password, savedCustomer.getPassword()));
        var openingEntry = ledgerRepository.findTop100ByAccount_Customer_EmailIgnoreCaseOrderByCreatedAtDesc(email)
                .get(0);
        org.junit.jupiter.api.Assertions.assertEquals(LedgerKind.ADJUSTMENT, openingEntry.getKind());
        org.junit.jupiter.api.Assertions.assertEquals(LedgerDirection.CREDIT, openingEntry.getDirection());
        org.junit.jupiter.api.Assertions.assertEquals(0, openingEntry.getAmount().compareTo(new java.math.BigDecimal("10000.00")));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"jordan@example.test","password":"%s"}
                                """.formatted(password)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.customer.email").value(email));

        JsonNode response = objectMapper.readTree(registration.getResponse().getContentAsString());
        String token = response.path("token").asText();
        String accountNumber = response.path("account").path("accountNumber").asText();

        mockMvc.perform(get("/api/accounts/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].accountNumber").value(accountNumber))
                .andExpect(jsonPath("$[0].balance").value(10000));

        mockMvc.perform(get("/api/accounts/me")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/admin/overview").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());

        var existingAccount = accountRepository.findByAccountNumber(accountNumber).orElseThrow();
        ledgerRepository.deleteAll(ledgerRepository.findTop100ByAccount_Customer_EmailIgnoreCaseOrderByCreatedAtDesc(email));
        existingAccount.setBalance(java.math.BigDecimal.ZERO);
        accountRepository.saveAndFlush(existingAccount);

        org.junit.jupiter.api.Assertions.assertEquals(1, accountService.backfillUninitializedAccounts());
        org.junit.jupiter.api.Assertions.assertEquals(0, accountService.backfillUninitializedAccounts());
        mockMvc.perform(get("/api/dashboard/summary").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalBalance").value(10000))
                .andExpect(jsonPath("$.recentTransactions[0].description").value("Simulated opening balance"));
    }
}