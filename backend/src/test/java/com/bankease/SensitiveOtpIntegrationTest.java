package com.bankease;

import java.util.Base64;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.bankease.account.BankAccountRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:bankeaseotp;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "app.account.initial-balance=0.00"
})
@AutoConfigureMockMvc
@ActiveProfiles("dev")
class SensitiveOtpIntegrationTest {
    private static final String TEST_SECRET = Base64.getEncoder().encodeToString(new byte[32]);
    private static final String PASSWORD = "BankEase-demo-2026!";

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
        @Autowired BankAccountRepository accountRepository;

    @DynamicPropertySource
    static void jwtProperties(DynamicPropertyRegistry registry) {
        registry.add("app.jwt.secret", () -> TEST_SECRET);
    }

    @Test
    void transferRequiresFreshOtpVerification() throws Exception {
        JsonNode owner = register("OTP Owner", "otp.owner@example.test");
        JsonNode recipient = register("OTP Recipient", "otp.recipient@example.test");
        String ownerToken = owner.path("token").asText();
        String recipientAccount = recipient.path("account").path("accountNumber").asText();
        String senderAccount = owner.path("account").path("accountNumber").asText();
        var sender = accountRepository.findByAccountNumber(senderAccount).orElseThrow();
        sender.setBalance(new java.math.BigDecimal("10.00"));
        accountRepository.saveAndFlush(sender);

        MvcResult beneficiary = mockMvc.perform(post("/api/beneficiaries")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("accountNumber", recipientAccount, "nickname", "Recipient"))))
                .andExpect(status().isCreated()).andReturn();
        long beneficiaryId = objectMapper.readTree(beneficiary.getResponse().getContentAsString()).path("id").asLong();

        String transferBody = json(Map.of("senderAccountNumber", senderAccount, "beneficiaryId", beneficiaryId,
                "amount", "1.00", "type", "IMMEDIATE", "remarks", "OTP test"));
        mockMvc.perform(post("/api/transfers")
                        .header("Authorization", "Bearer " + ownerToken)
                        .header("Idempotency-Key", "otp-transfer-key-01")
                        .contentType(MediaType.APPLICATION_JSON).content(transferBody))
                .andExpect(status().isPreconditionRequired());

        MvcResult otp = mockMvc.perform(post("/api/security/otp").header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.notice").value("DEVELOPMENT SIMULATION ONLY. No message was sent."))
                .andReturn();
        String code = objectMapper.readTree(otp.getResponse().getContentAsString()).path("verificationCode").asText();
        assertTrue(code.matches("[0-9]{6}"));

        mockMvc.perform(post("/api/security/otp/verify")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("code", code))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.verified").value(true));

        mockMvc.perform(post("/api/transfers")
                        .header("Authorization", "Bearer " + ownerToken)
                        .header("Idempotency-Key", "otp-transfer-key-01")
                        .contentType(MediaType.APPLICATION_JSON).content(transferBody))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/transfers")
                        .header("Authorization", "Bearer " + ownerToken)
                        .header("Idempotency-Key", "otp-transfer-key-02")
                        .contentType(MediaType.APPLICATION_JSON).content(transferBody))
                .andExpect(status().isPreconditionRequired());
    }

    private JsonNode register(String name, String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", name, "email", email, "phone", "+1 555 010 2040", "password", PASSWORD))))
                .andExpect(status().isCreated()).andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private String json(Object value) throws Exception { return objectMapper.writeValueAsString(value); }
}