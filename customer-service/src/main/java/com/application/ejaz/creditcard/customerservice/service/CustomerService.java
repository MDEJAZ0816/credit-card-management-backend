package com.application.ejaz.creditcard.customerservice.service;

import com.application.ejaz.creditcard.customerservice.dto.CustomerProfileRequest;
import com.application.ejaz.creditcard.customerservice.dto.CustomerProfileResponse;
import com.application.ejaz.creditcard.customerservice.entity.Customer;
import com.application.ejaz.creditcard.customerservice.repository.CustomerRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CustomerService {

    private final CustomerRepository repository;

    public CustomerService(CustomerRepository repository) {
        this.repository = repository;
    }

    // CREATE CUSTOMER PROFILE
    @Transactional
    public CustomerProfileResponse create(
            String email,
            CustomerProfileRequest request) {

        if (repository.existsByEmail(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Customer profile already exists"
            );
        }

        Customer customer = new Customer();

        customer.setEmail(email);
        customer.setActive(true);
        applyProfile(customer, request);

        try {
            Customer savedCustomer = repository.saveAndFlush(customer);
            return CustomerProfileResponse.from(savedCustomer);

        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Customer profile could not be created due to a data conflict",
                    ex
            );
        }
    }

    // GET CUSTOMER PROFILE
    @Transactional(readOnly = true)
    public CustomerProfileResponse get(String email) {
        Customer customer = findActiveCustomer(email);
        return CustomerProfileResponse.from(customer);
    }

    // UPDATE CUSTOMER PROFILE
    @Transactional
    public CustomerProfileResponse update(
            String email,
            CustomerProfileRequest request) {

        Customer customer = findActiveCustomer(email);
        applyProfile(customer, request);
        Customer updatedCustomer = repository.saveAndFlush(customer);
        return CustomerProfileResponse.from(updatedCustomer);
    }

    // SOFT DELETE CUSTOMER PROFILE
    @Transactional
    public CustomerProfileResponse delete(String email) {

        Customer customer = findActiveCustomer(email);

        customer.setActive(false);

        Customer deletedCustomer = repository.saveAndFlush(customer);

        return CustomerProfileResponse.from(deletedCustomer);
    }

    // FIND ACTIVE CUSTOMER
    private Customer findActiveCustomer(String email) {

        Customer customer = repository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Customer profile not found"
                ));

        if (!customer.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Customer profile is inactive"
            );
        }

        return customer;
    }

    // APPLY CUSTOMER PROFILE DETAILS
    private void applyProfile(
            Customer customer,
            CustomerProfileRequest request) {

        customer.setFirstName(request.firstName());
        customer.setLastName(request.lastName());
        customer.setMobileNumber(request.mobileNumber());
        customer.setAddress(request.address());
        customer.setCity(request.city());
        customer.setState(request.state());
        customer.setPincode(request.pincode());
    }
}