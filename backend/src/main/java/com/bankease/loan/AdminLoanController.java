package com.bankease.loan;

import com.bankease.loan.dto.LoanApplicationResponse;
import com.bankease.loan.dto.LoanDecisionRequest;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/loans")
public class AdminLoanController {
    private final LoanService service;
    public AdminLoanController(LoanService service) { this.service = service; }

    @GetMapping
    List<LoanApplicationResponse> all() { return service.allApplications(); }

    @PatchMapping("/{id}/decision")
    LoanApplicationResponse decide(Principal principal, @PathVariable Long id,
                                   @Valid @RequestBody LoanDecisionRequest request) {
        return service.decide(id, principal.getName(), request);
    }
}