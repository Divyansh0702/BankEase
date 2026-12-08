package com.bankease;

import java.util.Base64;
import java.util.Map;

import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.bankease.account.BankAccount;
import com.bankease.account.BankAccountRepository;
import com.bankease.audit.AuditEventRepository;
import com.bankease.customer.Customer;
import com.bankease.customer.CustomerRepository;
import com.bankease.customer.CustomerRole;
import com.bankease.transaction.LedgerDirection;
import com.bankease.transaction.LedgerEntryRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:bankeaseflows;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "app.account.initial-balance=0.00"
})
@AutoConfigureMockMvc
class BankingOperationsIntegrationTest {
    private static final String TEST_SECRET = Base64.getEncoder().encodeToString(new byte[32]);
    private static final String PASSWORD = "BankEase-demo-2026!";

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired CustomerRepository customerRepository;
    @Autowired BankAccountRepository accountRepository;
    @Autowired LedgerEntryRepository ledgerRepository;
    @Autowired AuditEventRepository auditRepository;

    @DynamicPropertySource
    static void jwtProperties(DynamicPropertyRegistry registry) {
        registry.add("app.jwt.secret", () -> TEST_SECRET);
    }

    @Test
    void bankingOperationsAreAtomicIdempotentAndOwnerScoped() throws Exception {
        JsonNode owner = register("Alex Owner", "alex.owner@example.test");
        JsonNode recipient = register("Riley Recipient", "riley.recipient@example.test");
        String ownerToken = owner.path("token").asText();
        String recipientToken = recipient.path("token").asText();
        String ownerAccount = owner.path("account").path("accountNumber").asText();
        String recipientAccount = recipient.path("account").path("accountNumber").asText();

        Customer ownerRecord = customerRepository.findByEmailIgnoreCase("alex.owner@example.test").orElseThrow();
        ownerRecord.setRole(CustomerRole.ADMIN);
        customerRepository.saveAndFlush(ownerRecord);

        mockMvc.perform(post("/api/admin/demo-credits")
                        .header("Authorization", "Bearer " + ownerToken)
                        .header("Idempotency-Key", "demo-credit-key-001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("accountNumber", ownerAccount, "amount", "1000.00"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.simulated").value(true))
                .andExpect(jsonPath("$.balanceAfter", equalTo(1000.0)));

        MvcResult beneficiaryResult = mockMvc.perform(post("/api/beneficiaries")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("accountNumber", recipientAccount, "nickname", "Riley"))))
                .andExpect(status().isCreated())
                .andReturn();
        long beneficiaryId = objectMapper.readTree(beneficiaryResult.getResponse().getContentAsString()).path("id").asLong();

        String transferBody = json(Map.of("senderAccountNumber", ownerAccount, "beneficiaryId", beneficiaryId,
                "amount", "100.00", "type", "IMMEDIATE", "remarks", "Shared costs"));
        MvcResult transferResult = mockMvc.perform(post("/api/transfers")
                        .header("Authorization", "Bearer " + ownerToken)
                        .header("Idempotency-Key", "transfer-key-0001")
                        .contentType(MediaType.APPLICATION_JSON).content(transferBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andReturn();
        String transferReference = objectMapper.readTree(transferResult.getResponse().getContentAsString()).path("reference").asText();
        mockMvc.perform(post("/api/transfers")
                        .header("Authorization", "Bearer " + ownerToken)
                        .header("Idempotency-Key", "transfer-key-0001")
                        .contentType(MediaType.APPLICATION_JSON).content(transferBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reference").value(transferReference));

        BankAccount ownerAfterTransfer = accountRepository.findByAccountNumber(ownerAccount).orElseThrow();
        BankAccount recipientAfterTransfer = accountRepository.findByAccountNumber(recipientAccount).orElseThrow();
        assertEquals(0, ownerAfterTransfer.getBalance().compareTo(new java.math.BigDecimal("900.00")));
        assertEquals(0, recipientAfterTransfer.getBalance().compareTo(new java.math.BigDecimal("100.00")));
        assertEquals(2, ledgerRepository.findAllByReferenceAndAccount_Customer_EmailIgnoreCaseOrderByCreatedAtDesc(
                transferReference, "alex.owner@example.test").size()
                + ledgerRepository.findAllByReferenceAndAccount_Customer_EmailIgnoreCaseOrderByCreatedAtDesc(
                transferReference, "riley.recipient@example.test").size());

        mockMvc.perform(post("/api/bill-payments")
                        .header("Authorization", "Bearer " + ownerToken)
                        .header("Idempotency-Key", "bill-payment-key-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("accountNumber", ownerAccount, "category", "ELECTRICITY",
                                "billReference", "ELEC-2026-07", "amount", "25.00"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PAID_SIMULATED"));
        assertEquals(0, accountRepository.findByAccountNumber(ownerAccount).orElseThrow().getBalance()
                .compareTo(new java.math.BigDecimal("875.00")));

        mockMvc.perform(get("/api/accounts/me/statement")
                        .header("Authorization", "Bearer " + ownerToken)
                        .param("accountNumber", recipientAccount))
                .andExpect(status().isNotFound());

        MvcResult statement = mockMvc.perform(get("/api/accounts/me/statement")
                        .header("Authorization", "Bearer " + ownerToken)
                        .param("accountNumber", ownerAccount))
                .andExpect(status().isOk())
                .andReturn();
        assertTrue(statement.getResponse().getContentAsString().contains(transferReference));
        MvcResult csvStatement = mockMvc.perform(get("/api/accounts/me/statement.csv")
                        .header("Authorization", "Bearer " + ownerToken)
                        .param("accountNumber", ownerAccount))
                .andExpect(status().isOk())
                .andReturn();
        assertTrue(csvStatement.getResponse().getContentAsString().startsWith(
                "reference,kind,direction,amount,balanceAfter,description,createdAt"));
        mockMvc.perform(get("/api/admin/overview").header("Authorization", "Bearer " + recipientToken))
                .andExpect(status().isForbidden());

        MvcResult loanResult = mockMvc.perform(post("/api/loans/applications")
                        .header("Authorization", "Bearer " + recipientToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("productCode", "PERSONAL", "amount", "10000.00",
                                "tenureMonths", 24, "purpose", "Education costs", "monthlyIncome", "4000.00"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.estimatedEmi").isNumber())
                .andReturn();
        long loanId = objectMapper.readTree(loanResult.getResponse().getContentAsString()).path("id").asLong();
        mockMvc.perform(patch("/api/admin/loans/{id}/decision", loanId)
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("status", "APPROVED", "reason", "Demo approval"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        mockMvc.perform(post("/api/investments")
                        .header("Authorization", "Bearer " + recipientToken)
                        .header("Idempotency-Key", "investment-key-01")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("accountNumber", recipientAccount, "type", "FIXED_DEPOSIT",
                                "amount", "50.00", "tenureMonths", 3))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ACTIVE_SIMULATED"))
                .andExpect(jsonPath("$.maturityAmount").isNumber());
        assertEquals(0, accountRepository.findByAccountNumber(recipientAccount).orElseThrow().getBalance()
                .compareTo(new java.math.BigDecimal("50.00")));

        assertTrue(auditRepository.count() >= 5);
        assertNotNull(ledgerRepository.findFirstByReferenceOrderByIdAsc(transferReference).orElseThrow());
        assertEquals(LedgerDirection.DEBIT, ledgerRepository
                .findAllByReferenceAndAccount_Customer_EmailIgnoreCaseOrderByCreatedAtDesc(
                        transferReference, "alex.owner@example.test").get(0).getDirection());
    }

    @Test
    void transferPreflightAllowsLocalOriginsAndIdempotencyHeader() throws Exception {
        for (String origin : java.util.List.of("http://localhost:5173", "http://127.0.0.1:5173")) {
            mockMvc.perform(options("/api/transfers")
                            .header("Origin", origin)
                            .header("Access-Control-Request-Method", "POST")
                            .header("Access-Control-Request-Headers", "authorization,content-type,idempotency-key"))
                    .andExpect(status().isOk())
                    .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                            .string("Access-Control-Allow-Origin", origin))
                    .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                            .string("Access-Control-Allow-Headers",
                                    org.hamcrest.Matchers.containsString("idempotency-key")));
        }
    }

    private JsonNode register(String name, String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", name, "email", email, "phone", "+1 555 010 2040", "password", PASSWORD))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private String json(Object value) throws Exception { return objectMapper.writeValueAsString(value); }
}