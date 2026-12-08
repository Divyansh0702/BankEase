package com.bankease.admin;

import com.bankease.audit.dto.AuditEventResponse;
import com.bankease.billing.dto.BillPaymentResponse;
import com.bankease.customer.dto.CustomerResponse;
import com.bankease.transaction.dto.TransferResponse;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final AdminService service;
    public AdminController(AdminService service) { this.service = service; }

    @GetMapping("/overview") AdminOverviewResponse overview() { return service.overview(); }
    @GetMapping("/customers") List<CustomerResponse> customers() { return service.customers(); }
    @GetMapping("/accounts") List<AdminAccountResponse> accounts() { return service.accounts(); }
    @GetMapping("/transfers") List<TransferResponse> transfers() { return service.transfers(); }
    @GetMapping("/bill-payments") List<BillPaymentResponse> billPayments() { return service.billPayments(); }
    @GetMapping("/audit") List<AuditEventResponse> audit() { return service.audit(); }

    @PostMapping("/demo-credits")
    @ResponseStatus(HttpStatus.CREATED)
    DemoCreditResponse demoCredit(Principal principal, @RequestHeader("Idempotency-Key") String key,
                                  @Valid @RequestBody DemoCreditRequest request) {
        return service.demoCredit(principal.getName(), key, request);
    }
}