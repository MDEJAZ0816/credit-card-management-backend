package com.application.ejaz.creditcard.customerservice.controller;

import com.application.ejaz.creditcard.customerservice.dto.CustomerProfileRequest;
import com.application.ejaz.creditcard.customerservice.dto.CustomerProfileResponse;
import com.application.ejaz.creditcard.customerservice.service.CustomerService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

@RestController
@RequestMapping("/api/customers/me")
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    // Create customer profile
    @PostMapping
    public ResponseEntity<CustomerProfileResponse> create(
            Authentication authentication,
            @Valid @RequestBody CustomerProfileRequest request) {

        CustomerProfileResponse response =
                customerService.create(authentication.getName(), request);

        return ResponseEntity
                .created(URI.create("/api/customers/me"))
                .body(response);
    }

    // Get logged-in customer profile
    @GetMapping
    public ResponseEntity<CustomerProfileResponse> get(
            Authentication authentication) {

        return ResponseEntity.ok(
                customerService.get(authentication.getName())
        );
    }

    // Update customer profile
    @PutMapping
    public ResponseEntity<CustomerProfileResponse> update(
            Authentication authentication,
            @Valid @RequestBody CustomerProfileRequest request) {

        return ResponseEntity.ok(
                customerService.update(authentication.getName(), request)
        );
    }

    // Delete customer profile
    @DeleteMapping
    public ResponseEntity<CustomerProfileResponse> delete(
            Authentication authentication) {

        return ResponseEntity.ok(
                customerService.delete(authentication.getName())
        );
    }
}