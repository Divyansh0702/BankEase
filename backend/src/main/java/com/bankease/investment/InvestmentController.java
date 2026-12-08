package com.bankease.investment;

import com.bankease.investment.dto.InvestmentProductResponse;
import com.bankease.investment.dto.InvestmentRequest;
import com.bankease.investment.dto.InvestmentResponse;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/investments")
public class InvestmentController {
    private final InvestmentService service;
    public InvestmentController(InvestmentService service) { this.service = service; }

    @GetMapping("/products")
    List<InvestmentProductResponse> products() { return service.products(); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    InvestmentResponse create(Principal principal, @RequestHeader("Idempotency-Key") String key,
                              @Valid @RequestBody InvestmentRequest request) {
        return service.create(principal.getName(), key, request);
    }

    @GetMapping
    List<InvestmentResponse> list(Principal principal) { return service.list(principal.getName()); }
}