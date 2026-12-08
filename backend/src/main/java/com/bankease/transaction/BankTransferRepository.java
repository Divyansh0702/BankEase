package com.bankease.transaction;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BankTransferRepository extends JpaRepository<BankTransfer, Long> {
    Optional<BankTransfer> findByReference(String reference);
    List<BankTransfer> findTop100ByCustomer_EmailIgnoreCaseOrderByCreatedAtDesc(String email);
    List<BankTransfer> findTop100ByOrderByCreatedAtDesc();
    List<BankTransfer> findTop100BySenderAccount_Customer_EmailIgnoreCaseOrReceiverAccount_Customer_EmailIgnoreCaseOrderByCreatedAtDesc(
            String senderEmail, String receiverEmail);
}