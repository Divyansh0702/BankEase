package com.bankease.beneficiary;

import com.bankease.beneficiary.dto.BeneficiaryRequest;
import com.bankease.beneficiary.dto.BeneficiaryResponse;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/beneficiaries")
public class BeneficiaryController {
    private final BeneficiaryService service;
    public BeneficiaryController(BeneficiaryService service) { this.service = service; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    BeneficiaryResponse add(Principal principal, @Valid @RequestBody BeneficiaryRequest request) {
        return service.add(principal.getName(), request);
    }

    @GetMapping
    List<BeneficiaryResponse> list(Principal principal) { return service.list(principal.getName()); }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void remove(Principal principal, @PathVariable Long id) { service.remove(principal.getName(), id); }
}