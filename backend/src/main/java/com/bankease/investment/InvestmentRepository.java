package com.bankease.investment;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InvestmentRepository extends JpaRepository<Investment, Long> {
    List<Investment> findTop100ByCustomer_EmailIgnoreCaseOrderByCreatedAtDesc(String email);
}