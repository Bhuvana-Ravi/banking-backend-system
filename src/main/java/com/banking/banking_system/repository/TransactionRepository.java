package com.banking.banking_system.repository;

import com.banking.banking_system.entity.Transaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    List<Transaction> findByAccountNumberOrderByTransactionDateDesc(String accountNumber);

    boolean existsByReferenceId(String referenceId);

    boolean existsByRequestId(String requestId);

    Page<Transaction> findByAccountNumber(String AccountNumber, Pageable pageable);
}
