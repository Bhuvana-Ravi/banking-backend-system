package com.banking.banking_system.service;

import com.banking.banking_system.dto.LoginRequest;
import com.banking.banking_system.dto.LoginResponse;
import com.banking.banking_system.dto.RegistrationRequest;
import com.banking.banking_system.entity.Customer;
import com.banking.banking_system.jwt.JwtService;
import com.banking.banking_system.repository.CustomerRepository;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public CustomerService(CustomerRepository customerRepository,
                           PasswordEncoder passwordEncoder,
                           AuthenticationManager authenticationManager,
                           JwtService jwtService){
        this.customerRepository=customerRepository;
        this.passwordEncoder=passwordEncoder;
        this.authenticationManager=authenticationManager;
        this.jwtService=jwtService;
    }

    public Customer registerCustomer(RegistrationRequest request){
        if(customerRepository.existsByEmail(request.getEmail())){
            throw new IllegalArgumentException("Email already registered");
        }

        Customer customer = new Customer();

        customer.setName(request.getName());
        customer.setEmail(request.getEmail());
        customer.setPassword(passwordEncoder.encode(request.getPassword()));
        return customerRepository.save(customer);
    }

    public LoginResponse login(LoginRequest request){

//        Customer customer=customerRepository.findByEmail(request.getEmail())
//                .orElseThrow(() -> new IllegalArgumentException("Invalid email or password"));
//
//        if(!passwordEncoder.matches(request.getPassword(),  customer.getPassword())){
//            throw new IllegalArgumentException("Invalid email or password");
//        }
//
//        return "Login successful";

        try{

            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.getEmail(),
                            request.getPassword()
                    )
            );

            String token = jwtService.generateToken(request.getEmail());
            return new LoginResponse(
                    token,
                    "Bearer",
                    "Login Successful!"
            );
        }
        catch (AuthenticationException ex) {
            throw new BadCredentialsException("Invalid email or password");
        }

    }
}
