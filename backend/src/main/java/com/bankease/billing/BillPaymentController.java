package com.bankease.billing;

import com.bankease.billing.dto.BillPaymentRequest;
import com.bankease.billing.dto.BillPaymentResponse;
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
@RequestMapping("/api/bill-payments")
public class BillPaymentController {
    private final BillPaymentService service;
    public BillPaymentController(BillPaymentService service) { this.service = service; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    BillPaymentResponse pay(Principal principal, @RequestHeader("Idempotency-Key") String idempotencyKey,
                            @Valid @RequestBody BillPaymentRequest request) {
        return service.pay(principal.getName(), idempotencyKey, request);
    }

    @GetMapping
    List<BillPaymentResponse> list(Principal principal) { return service.list(principal.getName()); }

    @GetMapping("/{reference}/receipt")
    BillPaymentResponse receipt(Principal principal, @PathVariable String reference) {
        return service.receipt(principal.getName(), reference);
    }
}