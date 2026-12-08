package com.bankease.beneficiary;

import com.bankease.account.AccountStatus;
import com.bankease.account.BankAccount;
import com.bankease.account.BankAccountRepository;
import com.bankease.beneficiary.dto.BeneficiaryRequest;
import com.bankease.beneficiary.dto.BeneficiaryResponse;
import com.bankease.customer.Customer;
import com.bankease.customer.CustomerRepository;
import com.bankease.exception.ApiException;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BeneficiaryService {
    private final CustomerRepository customerRepository;
    private final BankAccountRepository accountRepository;
    private final BeneficiaryRepository beneficiaryRepository;

    public BeneficiaryService(CustomerRepository customerRepository, BankAccountRepository accountRepository,
                              BeneficiaryRepository beneficiaryRepository) {
        this.customerRepository = customerRepository;
        this.accountRepository = accountRepository;
        this.beneficiaryRepository = beneficiaryRepository;
    }

    @Transactional
    public BeneficiaryResponse add(String email, BeneficiaryRequest request) {
        Customer customer = customerRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Customer session is no longer active."));
        BankAccount target = accountRepository.findByAccountNumber(request.accountNumber())
                .filter(account -> account.getAccountStatus() == AccountStatus.ACTIVE)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Active BankEase account was not found."));
        if (target.getCustomer().getId().equals(customer.getId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "You cannot add your own account as a beneficiary.");
        }
        if (beneficiaryRepository.existsByCustomer_IdAndAccount_Id(customer.getId(), target.getId())) {
            throw new ApiException(HttpStatus.CONFLICT, "This account is already a beneficiary.");
        }
        return BeneficiaryResponse.from(beneficiaryRepository.save(new Beneficiary(customer, target, request.nickname().trim())));
    }

    @Transactional(readOnly = true)
    public List<BeneficiaryResponse> list(String email) {
        return beneficiaryRepository.findAllByCustomer_EmailIgnoreCaseOrderByCreatedAtDesc(email)
                .stream().map(BeneficiaryResponse::from).toList();
    }

    @Transactional
    public void remove(String email, Long id) {
        Beneficiary beneficiary = beneficiaryRepository.findByIdAndCustomer_EmailIgnoreCase(id, email)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Beneficiary was not found."));
        beneficiaryRepository.delete(beneficiary);
    }
}