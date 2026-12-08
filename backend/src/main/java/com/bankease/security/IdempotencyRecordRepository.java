package com.bankease.security;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IdempotencyRecordRepository extends JpaRepository<IdempotencyRecord, Long> {
    Optional<IdempotencyRecord> findByCustomer_IdAndIdempotencyKey(Long customerId, String idempotencyKey);
}