package com.application.ejaz.creditcard.customerservice.service;

import com.application.ejaz.creditcard.customerservice.DTO.CustomerProfileRequest;
import com.application.ejaz.creditcard.customerservice.DTO.CustomerProfileResponse;
import com.application.ejaz.creditcard.customerservice.entity.Customer;
import com.application.ejaz.creditcard.customerservice.repository.CustomerRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;

    public CustomerService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    // ==========================================
    // 1. CREATE CUSTOMER PROFILE
    // ==========================================

    @Transactional
    public CustomerProfileResponse createProfile(
            String customerEmail,
            CustomerProfileRequest request
    ) {

        validateCustomerEmail(customerEmail);

        if (customerRepository.existsByEmail(customerEmail)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Customer profile already exists"
            );
        }

        Customer customer = new Customer();

        customer.setEmail(customerEmail);
        customer.setFirstName(request.firstName().trim());
        customer.setLastName(request.lastName().trim());
        customer.setMobileNumber(request.mobileNumber());
        customer.setAddress(request.address());
        customer.setCity(request.city());
        customer.setState(request.state());
        customer.setPincode(request.pincode());
        customer.setActive(true);

        Customer saved = customerRepository.saveAndFlush(customer);

        return CustomerProfileResponse.from(saved);
    }

    // ==========================================
    // 2. GET AUTHENTICATED CUSTOMER PROFILE
    // ==========================================

    @Transactional(readOnly = true)
    public CustomerProfileResponse getMyProfile(
            String customerEmail
    ) {

        validateCustomerEmail(customerEmail);

        Customer customer = customerRepository
                .findByEmail(customerEmail)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Customer profile not found"
                ));

        return CustomerProfileResponse.from(customer);
    }

    // ==========================================
    // 3. UPDATE CUSTOMER PROFILE
    // ==========================================

    @Transactional
    public CustomerProfileResponse updateMyProfile(
            String customerEmail,
            CustomerProfileRequest request
    ) {

        validateCustomerEmail(customerEmail);

        Customer customer = customerRepository
                .findByEmail(customerEmail)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Customer profile not found"
                ));

        if (!customer.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Inactive customer profile cannot be updated"
            );
        }

        customer.setFirstName(request.firstName().trim());
        customer.setLastName(request.lastName().trim());
        customer.setMobileNumber(request.mobileNumber());
        customer.setAddress(request.address());
        customer.setCity(request.city());
        customer.setState(request.state());
        customer.setPincode(request.pincode());

        Customer updated = customerRepository.saveAndFlush(customer);

        return CustomerProfileResponse.from(updated);
    }

    // ==========================================
    // SHARED VALIDATION
    // ==========================================

    private void validateCustomerEmail(String customerEmail) {

        if (customerEmail == null || customerEmail.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authenticated customer identity is required"
            );
        }
    }
}