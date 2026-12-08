package com.bankease.loan;

import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LoanApplicationRepository extends JpaRepository<LoanApplication, Long> {
    List<LoanApplication> findTop100ByCustomer_EmailIgnoreCaseOrderByCreatedAtDesc(String email);
    Optional<LoanApplication> findByIdAndCustomer_EmailIgnoreCase(Long id, String email);
    List<LoanApplication> findTop100ByOrderByCreatedAtDesc();
    long countByStatus(LoanStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select application from LoanApplication application where application.id = :id")
    Optional<LoanApplication> lockById(@Param("id") Long id);
}