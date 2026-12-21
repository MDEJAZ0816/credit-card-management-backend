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

    public CustomerProfileResponse create(String email, CustomerProfileRequest request) {
        if (repository.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Customer profile already exists");
        }

        Customer customer = new Customer();
        customer.setEmail(email);
        applyProfile(customer, request);
        try {
            return CustomerProfileResponse.from(repository.saveAndFlush(customer));
        } catch (DataIntegrityViolationException ex) {
            if (repository.existsByEmail(email)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Customer profile already exists", ex);
            }
            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public CustomerProfileResponse get(String email) {
        return CustomerProfileResponse.from(findCustomer(email));
    }

    @Transactional
    public CustomerProfileResponse update(String email, CustomerProfileRequest request) {
        Customer customer = findCustomer(email);
        applyProfile(customer, request);
        return CustomerProfileResponse.from(repository.saveAndFlush(customer));
    }

    private Customer findCustomer(String email) {
        return repository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Customer profile not found"));
    }

    private void applyProfile(Customer customer, CustomerProfileRequest request) {
        customer.setFirstName(request.firstName());
        customer.setLastName(request.lastName());
        customer.setMobileNumber(request.mobileNumber());
        customer.setAddress(request.address());
        customer.setCity(request.city());
        customer.setState(request.state());
        customer.setPincode(request.pincode());
    }
}
