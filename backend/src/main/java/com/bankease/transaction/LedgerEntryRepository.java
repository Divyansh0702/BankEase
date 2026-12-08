package com.bankease.transaction;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LedgerEntryRepository extends JpaRepository<LedgerEntry, Long> {
    List<LedgerEntry> findTop100ByAccount_Customer_EmailIgnoreCaseOrderByCreatedAtDesc(String email);
        List<LedgerEntry> findAllByReferenceAndAccount_Customer_EmailIgnoreCaseOrderByCreatedAtDesc(String reference, String email);
        java.util.Optional<LedgerEntry> findFirstByReferenceOrderByIdAsc(String reference);

    @Query("select entry from LedgerEntry entry where entry.account.id = :accountId "
            + "and entry.createdAt >= :from and entry.createdAt < :to order by entry.createdAt desc")
    List<LedgerEntry> findStatement(@Param("accountId") Long accountId, @Param("from") Instant from,
                                    @Param("to") Instant to);

    @Query("select coalesce(sum(entry.amount), 0) from LedgerEntry entry where entry.account.id = :accountId "
            + "and entry.direction = com.bankease.transaction.LedgerDirection.DEBIT and entry.createdAt >= :since")
    BigDecimal sumDebitsSince(@Param("accountId") Long accountId, @Param("since") Instant since);
}