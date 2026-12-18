package com.banking.banking_system.controller;


import com.banking.banking_system.dto.DepositRequest;
import com.banking.banking_system.dto.TransferRequest;
import com.banking.banking_system.dto.WithdrawRequest;
import com.banking.banking_system.entity.BankAccount;
import com.banking.banking_system.entity.Transaction;
import com.banking.banking_system.service.BankAccountService;
import jakarta.validation.Valid;
import org.apache.catalina.util.Strftime;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.parameters.P;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/accounts")
public class BankAccountController {

    private final BankAccountService bankAccountService;

    public BankAccountController(BankAccountService bankAccountService){
        this.bankAccountService=bankAccountService;
    }

    @PostMapping("/create")
    public ResponseEntity<BankAccount> createAccount(Authentication authentication){

        String email=authentication.getName();

        BankAccount account= bankAccountService.createAccount(email);

        return ResponseEntity.ok(account);
    }

    @GetMapping("/my-accounts")
    public ResponseEntity<List<BankAccount>> getMyAccounts(Authentication authentication){

        String email=authentication.getName();

        List<BankAccount> accounts=bankAccountService.getMyAccounts(email);

        return ResponseEntity.ok(accounts);
    }

    @GetMapping("/{accountNumber}")
    public ResponseEntity<BankAccount> getAccount(
            @PathVariable String accountNumber, Authentication authentication
    ){

        String email=authentication.getName();

        BankAccount account= bankAccountService.getAccount(accountNumber, email);

        return ResponseEntity.ok(account);
    }

    @PostMapping("/deposit")
    public ResponseEntity<String> deposit(@Valid @RequestBody DepositRequest request,
                                          Authentication authentication){

        String email=authentication.getName();

        String result= bankAccountService.deposit(
                request.getAccountNumber(),
                email,
                request.getAmount(),
                request.getRequestId()
        );

        return ResponseEntity.ok(result);
    }

    @PostMapping("/transfer")
    public ResponseEntity<String> transfer(
            @Valid @RequestBody TransferRequest request,
            Authentication authentication
            ){

        String email= authentication.getName();

        String result=bankAccountService.transfer(
                request.getFromAccountNumber(),
                request.getToAccountNumber(),
                email,
                request.getAmount(),
                request.getRequestId()
        );

        return ResponseEntity.ok(result);

    }

    @GetMapping("/{accountNumber}/balance")
    public ResponseEntity<String> getBalance(
            @PathVariable String accountNumber,
            Authentication authentication
    ){

        String email=authentication.getName();

        BigDecimal balance=bankAccountService.getBalance(
                accountNumber,email
        );

        String message = "Your current balance is: "+balance;
        return ResponseEntity.ok(message);
    }

//    @GetMapping("/{accountNumber}/transactions")
//    public ResponseEntity<List<Transaction>> getTransactionHistory(
//            @PathVariable String accountNumber,
//            Authentication authentication
//    ){
//
//        String email= authentication.getName();
//
//        List<Transaction> transactions=
//                bankAccountService.getTransactionHistory(accountNumber, email);
//
//        return ResponseEntity.ok(transactions);
//    }

    @PatchMapping("/{accountNumber}/close")
    public ResponseEntity<String> closeAccount(
            @PathVariable String accountNumber,
            Authentication authentication
    ){

        String email=authentication.getName();

        String result=bankAccountService.closeAccount(
                accountNumber,email
        );
        return ResponseEntity.ok(result);
    }

    //----  Withdraw -----

    @PostMapping("/withdraw")
    public ResponseEntity<String > withdraw(
            @Valid @RequestBody WithdrawRequest request,
            Authentication authentication
            ){

        String email= authentication.getName();;

        String result= bankAccountService.withdraw(
                request.getAccountNumber(),
                email,
                request.getAmount(),
                request.getRequestId()
        );

        return ResponseEntity.ok(result);
    }

    @GetMapping("/{accountNumber}/transactions")
    public ResponseEntity<Page<Transaction>> getTransactionHistory(
            @PathVariable String accountNumber,
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "transactionDate") String sortBy,
            @RequestParam(defaultValue = "DESC") String direction

    ){

        if(page>0 || size<=0||size>100){
            throw new IllegalArgumentException(
                    "Page must be 0 or greater and size must between 1 and 100"
            );
        }

        Set<String> allowedSortFields= Set.of(
                "id",
                "amount",
                "transactionDate",
                "transactionType"
        );

        String email= authentication.getName();

        Sort.Direction sortDirection=
                Sort.Direction.fromString(direction);

        Pageable pageable= PageRequest.of(
                page,
                size,
                Sort.by(sortDirection, sortBy)
        );

        Page<Transaction> transactions=
                bankAccountService.getTransactionHistory(accountNumber,email,pageable);


        return ResponseEntity.ok(transactions);
    }
}
