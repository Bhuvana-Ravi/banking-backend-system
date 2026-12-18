package com.banking.banking_system.service;


import com.banking.banking_system.entity.BankAccount;
import com.banking.banking_system.entity.Customer;
import com.banking.banking_system.entity.Transaction;
import com.banking.banking_system.repository.BankAccountRepository;
import com.banking.banking_system.repository.CustomerRepository;
import com.banking.banking_system.repository.TransactionRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class BankAccountService {

    private final BankAccountRepository bankAccountRepository;
    private final CustomerRepository customerRepository;
    private final TransactionRepository transactionRepository;

    public BankAccountService(BankAccountRepository bankAccountRepository,
                              CustomerRepository customerRepository,
                              TransactionRepository transactionRepository){
        this.bankAccountRepository=bankAccountRepository;
        this.customerRepository=customerRepository;
        this.transactionRepository=transactionRepository;
    }

    private String generateAccountNumber(){

        SecureRandom random= new SecureRandom();

        StringBuilder accountNumber= new StringBuilder();

        accountNumber.append(random.nextInt(9)+1);
        for(int i=1;i<12;i++){
            accountNumber.append(random.nextInt(10));
        }

        return accountNumber.toString();
    }

    //  ---- Reference Id ---

    private String generateReferenceId(){
        return "TXN-" + UUID.randomUUID();
    }

    public BankAccount createAccount(String email){

        Customer customer= customerRepository.findByEmail(email)
                .orElseThrow(()->
                        new RuntimeException("Customer not found"));

        BankAccount account= new BankAccount();

        account.setAccountNumber(generateAccountNumber());
        account.setBalance(BigDecimal.ZERO);
        account.setCustomer(customer);

        return bankAccountRepository.save(account);
    }

    public List<BankAccount> getMyAccounts(String email){

        return bankAccountRepository.findByCustomer_Email(email);
    }

    public BankAccount getAccount(String accountNumber, String email){

        return bankAccountRepository
                .findByAccountNumberAndCustomer_Email(accountNumber,email)
                .orElseThrow(()-> new RuntimeException("Account not found"));
    }

    // ---- DEPOSIT ----

    @Transactional
    public String deposit(String accountNumber, String email, BigDecimal amount, String requestId){

        if(transactionRepository.existsByRequestId(requestId)){
            throw new RuntimeException("Duplicate transaction request");
        }

        if(amount==null || amount.compareTo(BigDecimal.ZERO)<=0){
            throw new IllegalArgumentException("Deposit amount must be greater than zero");
        }

        BankAccount account=bankAccountRepository
                .findByAccountNumberAndCustomer_Email(accountNumber, email)
                .orElseThrow(()->new RuntimeException("Account not found"));

        account.setBalance(account.getBalance().add(amount));

        bankAccountRepository.save(account);

        Transaction transaction=new Transaction();

        transaction.setTransactionType("DEPOSIT");
        transaction.setAmount(amount);
        transaction.setAccountNumber(accountNumber);
        transaction.setBalanceAfterTransaction(account.getBalance());
        transaction.setTransactionDate(LocalDateTime.now());
        transaction.setReferenceId(generateReferenceId());
        transaction.setRequestId(requestId);

        transactionRepository.save(transaction);

        return "Amount deposited successfully. Updated balance: "+ account.getBalance();
    }

    // ---- TRANSFER -----

    @Transactional
    public String transfer(String fromAccountNumber,
                           String toAccountNumber,
                           String email,
                           BigDecimal amount, String requestId){

        if (transactionRepository.existsByRequestId(requestId)) {
            throw new RuntimeException("Duplicate transaction request");
        }

        if(fromAccountNumber.equals(toAccountNumber)){
            throw new IllegalArgumentException("Cannot transfer to the same account");
        }

        if(amount==null || amount.compareTo(BigDecimal.ZERO)<=0){
            throw new IllegalArgumentException("Transfer amount must be greater than zero");
        }

        //---- Concurrent transaction handle -----

        BankAccount firstAccount;
        BankAccount secondAccount;

        if(fromAccountNumber.compareTo(toAccountNumber)<0){
            firstAccount=bankAccountRepository
                    .findByAccountNumberWithLock(fromAccountNumber)
                    .orElseThrow(()-> new RuntimeException("Sender account not found"));

            secondAccount=bankAccountRepository
                    .findByAccountNumberWithLock(toAccountNumber)
                    .orElseThrow(()->new RuntimeException("Receiver account not found"));
        }else{

            firstAccount=bankAccountRepository
                    .findByAccountNumberWithLock(toAccountNumber)
                    .orElseThrow(()->new RuntimeException("Receiver account not found"));

            secondAccount = bankAccountRepository
                    .findByAccountNumberWithLock(fromAccountNumber)
                    .orElseThrow(() -> new RuntimeException("Sender account not found"));
        }

        BankAccount sender;
        BankAccount receiver;

        if(firstAccount.getAccountNumber().equals(toAccountNumber)){
            sender=firstAccount;
            receiver=secondAccount;
        }else{
            sender=secondAccount;
            receiver=firstAccount;
        }

        if(!sender.getCustomer().getEmail().equals(email)){
            throw new RuntimeException("Sender account not found");
        }

        if(!"ACTIVE".equals(sender.getStatus())||
        !"ACTIVE".equals(receiver.getStatus())){
            throw new RuntimeException("Cannot transfer using a closed account");
        }

        if(sender.getBalance().compareTo(amount)<0){
            throw new RuntimeException("Insufficient balance");
        }


//        BankAccount sender=bankAccountRepository
//                .findByAccountNumberAndCustomer_Email(fromAccountNumber, email)
//                .orElseThrow(()->new RuntimeException("Sender account not found"));
//
//        BankAccount receiver=bankAccountRepository
//                .findByAccountNumber(toAccountNumber)
//                .orElseThrow(()->new RuntimeException("Receiver account not found"));


        sender.setBalance(sender.getBalance().subtract(amount));

        receiver.setBalance(receiver.getBalance().add(amount));

        bankAccountRepository.save(sender);
        bankAccountRepository.save(receiver);

        Transaction debit= new Transaction();

        debit.setTransactionType("DEBIT");
        debit.setAmount(amount);
        debit.setAccountNumber(fromAccountNumber);
        debit.setFromAccountNumber(fromAccountNumber);
        debit.setToAccountNumber(toAccountNumber);
        debit.setAmount(amount);
        debit.setBalanceAfterTransaction(sender.getBalance());
        debit.setTransactionDate(LocalDateTime.now());
        debit.setReferenceId(generateReferenceId());
        debit.setRequestId(requestId);

        transactionRepository.save(debit);

        Transaction credit=new Transaction();

        credit.setTransactionType("CREDIT");
        credit.setAmount(amount);
        credit.setAccountNumber(toAccountNumber);

        credit.setFromAccountNumber(fromAccountNumber);
        credit.setToAccountNumber(toAccountNumber);
        credit.setBalanceAfterTransaction(receiver.getBalance());
        credit.setTransactionDate(LocalDateTime.now());
        credit.setReferenceId(generateReferenceId());
        //credit.setRequestId(requestId);

        //System.out.println("Sender balance: " + sender.getBalance());
        //System.out.println("Receiver balance: " + receiver.getBalance());

        transactionRepository.save(credit);
        transactionRepository.save(debit);

        return "Money Transferred successfully";
    }

    public BigDecimal getBalance(String accountNumber, String email){

        BankAccount account=bankAccountRepository
                .findByAccountNumberAndCustomer_Email(accountNumber,email)
                .orElseThrow(()->new RuntimeException("Account not found"));

        return account.getBalance();
    }

    public List<Transaction> getTransactionHistory(String accountNumber, String email){

        bankAccountRepository
                .findByAccountNumberAndCustomer_Email(accountNumber, email)
                .orElseThrow(()-> new RuntimeException("Account not found"));

        return transactionRepository
                .findByAccountNumberOrderByTransactionDateDesc(accountNumber);
    }

    @Transactional
    public String closeAccount(String accountNumber, String email){

        BankAccount account=bankAccountRepository
                .findByAccountNumberAndCustomer_Email(accountNumber, email)
                .orElseThrow(()->new RuntimeException("Account not found"));

        if("CLOSED".equals(account.getStatus())){
            throw new RuntimeException("Account is already closed");
        }

        if(account.getBalance().compareTo(BigDecimal.ZERO)>0){
            throw new RuntimeException(
                    "Please withdraw your remaining balance before closing the account"
            );
        }
        account.setStatus("CLOSED");

        bankAccountRepository.save(account);

        return "Bank Account closed successfully";
    }

    //---------- Withdraw API -------

    @Transactional
    public String withdraw(String accountNumber, String email, BigDecimal amount, String requestId){

        if(transactionRepository.existsByRequestId(requestId)){
            throw new RuntimeException("Duplicate transaction request");
        }

        if(amount==null || amount.compareTo(BigDecimal.ZERO)<=0){
            throw new IllegalArgumentException("Withdraw amount must be greater than zero");
        }

        BankAccount account= bankAccountRepository
                .findByAccountNumberAndCustomer_Email(accountNumber, email)
                .orElseThrow(()-> new RuntimeException("Account not found"));

        //System.out.println("Account status: [" + account.getStatus() + "]");

        if(!"ACTIVE".equals(account.getStatus())){
            throw new RuntimeException("Cannot withdraw from a closed account");
        }

        if(account.getBalance().compareTo(amount)<0){
            throw new RuntimeException("Insufficient balance");
        }

        account.setBalance(account.getBalance().subtract(amount));

        bankAccountRepository.save(account);

        Transaction transaction= new Transaction();

        transaction.setTransactionType("WITHDRAW");
        transaction.setAccountNumber(accountNumber);
        transaction.setAmount(amount);
        transaction.setBalanceAfterTransaction(account.getBalance());
        transaction.setTransactionDate(LocalDateTime.now());
        transaction.setReferenceId(generateReferenceId());
        transaction.setRequestId(requestId);

        transactionRepository.save(transaction);

        return "Amount withdraw successfully";
    }

    @Transactional(readOnly=true)
    public Page<Transaction> getTransactionHistory(
            String accountNumber,
            String email,
            Pageable pageable
    ){
        bankAccountRepository
                .findByAccountNumberAndCustomer_Email(accountNumber,email)
                .orElseThrow(()->new RuntimeException("Account not found"));

        return transactionRepository.findByAccountNumber(accountNumber,pageable);
    }
}
