package com.banking.banking_system.controller;

import com.banking.banking_system.dto.LoginRequest;
import com.banking.banking_system.dto.LoginResponse;
import com.banking.banking_system.dto.RegistrationRequest;
import com.banking.banking_system.entity.Customer;
import com.banking.banking_system.service.CustomerService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/customers")
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService){
        this.customerService=customerService;
    }

    @PostMapping("/register")
    public ResponseEntity<String> registerCustomer(@Valid @RequestBody RegistrationRequest request){
        customerService.registerCustomer(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body("Customer registered successfully");

    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request){

        LoginResponse response = customerService.login(request);
        return ResponseEntity.ok(response);
    }

}
