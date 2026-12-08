package com.bankease.billing;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BillPaymentRepository extends JpaRepository<BillPayment, Long> {
    Optional<BillPayment> findByReference(String reference);
    Optional<BillPayment> findByReferenceAndCustomer_EmailIgnoreCase(String reference, String email);
    List<BillPayment> findTop100ByCustomer_EmailIgnoreCaseOrderByCreatedAtDesc(String email);
    List<BillPayment> findTop100ByOrderByCreatedAtDesc();
}