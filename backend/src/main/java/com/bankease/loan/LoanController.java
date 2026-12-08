package com.bankease.loan;

import com.bankease.loan.dto.LoanApplicationRequest;
import com.bankease.loan.dto.LoanApplicationResponse;
import com.bankease.loan.dto.LoanEstimateRequest;
import com.bankease.loan.dto.LoanEstimateResponse;
import com.bankease.loan.dto.LoanProductResponse;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/loans")
public class LoanController {
    private final LoanService service;
    public LoanController(LoanService service) { this.service = service; }

    @GetMapping("/products")
    List<LoanProductResponse> products() { return service.products(); }

    @PostMapping("/estimate")
    LoanEstimateResponse estimate(@Valid @RequestBody LoanEstimateRequest request) { return service.estimate(request); }

    @PostMapping("/applications")
    @ResponseStatus(HttpStatus.CREATED)
    LoanApplicationResponse apply(Principal principal, @Valid @RequestBody LoanApplicationRequest request) {
        return service.apply(principal.getName(), request);
    }

    @GetMapping("/applications")
    List<LoanApplicationResponse> mine(Principal principal) { return service.mine(principal.getName()); }
}