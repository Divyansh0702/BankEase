package com.bankease.account;

import java.util.List;
import java.util.Collection;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

public interface BankAccountRepository extends JpaRepository<BankAccount, Long> {
    boolean existsByAccountNumber(String accountNumber);
    Optional<BankAccount> findByAccountNumber(String accountNumber);
    Optional<BankAccount> findByAccountNumberAndCustomer_Id(String accountNumber, Long customerId);
    Optional<BankAccount> findByAccountNumberAndCustomer_EmailIgnoreCase(String accountNumber, String email);
    List<BankAccount> findAllByCustomer_EmailIgnoreCase(String email);
    List<BankAccount> findTop200ByOrderByCreatedAtDesc();

        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("select account from BankAccount account where account.balance = 0 "
            + "and account.accountStatus = com.bankease.account.AccountStatus.ACTIVE "
            + "and not exists (select entry.id from LedgerEntry entry where entry.account = account) "
            + "order by account.id")
        List<BankAccount> lockUninitializedAccounts();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select account from BankAccount account where account.id in :ids order by account.id")
    List<BankAccount> lockAllByIds(@Param("ids") Collection<Long> ids);
}