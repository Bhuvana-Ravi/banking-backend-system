package com.banking.banking_system.repository;

import com.banking.banking_system.entity.BankAccount;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BankAccountRepository extends JpaRepository<BankAccount, Long> {

    List<BankAccount> findByCustomer_Email(String email);

    Optional<BankAccount> findByAccountNumberAndCustomer_Email(String accountNumber, String email);

    Optional<BankAccount> findByAccountNumber(String accountNumber);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM BankAccount b WHERE b.accountNumber= :accountNumber")
    Optional<BankAccount> findByAccountNumberWithLock(
            @Param("accountNumber") String accountNumber
    );


}
