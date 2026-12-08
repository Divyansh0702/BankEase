package com.bankease.beneficiary;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BeneficiaryRepository extends JpaRepository<Beneficiary, Long> {
    List<Beneficiary> findAllByCustomer_EmailIgnoreCaseOrderByCreatedAtDesc(String email);
    Optional<Beneficiary> findByIdAndCustomer_EmailIgnoreCase(Long id, String email);
    boolean existsByCustomer_IdAndAccount_Id(Long customerId, Long accountId);
}