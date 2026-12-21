package com.application.ejaz.creditcard.customerservice.controller;

import com.application.ejaz.creditcard.customerservice.dto.CustomerProfileRequest;
import com.application.ejaz.creditcard.customerservice.dto.CustomerProfileResponse;
import com.application.ejaz.creditcard.customerservice.service.CustomerService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/api/customers/me")
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @PostMapping
    public ResponseEntity<CustomerProfileResponse> create(
            Authentication authentication, @Valid @RequestBody CustomerProfileRequest request) {
        return ResponseEntity.created(URI.create("/api/customers/me"))
                .body(customerService.create(authentication.getName(), request));
    }

    @GetMapping
    public CustomerProfileResponse get(Authentication authentication) {
        return customerService.get(authentication.getName());
    }

    @PutMapping
    public CustomerProfileResponse update(
            Authentication authentication, @Valid @RequestBody CustomerProfileRequest request) {
        return customerService.update(authentication.getName(), request);
    }
}
