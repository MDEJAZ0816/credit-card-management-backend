package com.application.ejaz.creditcard.customerservice.service;

import com.application.ejaz.creditcard.customerservice.dto.CustomerProfileRequest;
import com.application.ejaz.creditcard.customerservice.entity.Customer;
import com.application.ejaz.creditcard.customerservice.repository.CustomerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CustomerServiceTest {

    private CustomerRepository repository;
    private CustomerService service;

    @BeforeEach
    void setUp() {
        repository = mock(CustomerRepository.class);
        service = new CustomerService(repository);
    }

    @Test
    void createsProfileForAuthenticatedEmail() {
        when(repository.saveAndFlush(any(Customer.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.create("customer@example.test", request("First"));

        assertEquals("customer@example.test", result.email());
        assertEquals("First", result.firstName());
    }

    @Test
    void rejectsDuplicateProfile() {
        when(repository.existsByEmail("customer@example.test")).thenReturn(true);

        var exception = assertThrows(ResponseStatusException.class,
                () -> service.create("customer@example.test", request("First")));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(repository, never()).saveAndFlush(any(Customer.class));
    }

    @Test
    void rejectsConcurrentDuplicateProfile() {
        when(repository.existsByEmail("customer@example.test")).thenReturn(false, true);
        when(repository.saveAndFlush(any(Customer.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate"));

        var exception = assertThrows(ResponseStatusException.class,
                () -> service.create("customer@example.test", request("First")));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
    }

    @Test
    void updatesOnlyProfileFoundForAuthenticatedEmail() {
        Customer customer = new Customer();
        customer.setEmail("customer@example.test");
        when(repository.findByEmail("customer@example.test")).thenReturn(Optional.of(customer));
        when(repository.saveAndFlush(customer)).thenReturn(customer);

        var result = service.update("customer@example.test", request("Updated"));

        assertEquals("customer@example.test", result.email());
        assertEquals("Updated", result.firstName());
        verify(repository).findByEmail("customer@example.test");
    }

    @Test
    void returnsNotFoundForMissingProfile() {
        when(repository.findByEmail("missing@example.test")).thenReturn(Optional.empty());

        var exception = assertThrows(ResponseStatusException.class,
                () -> service.get("missing@example.test"));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    private CustomerProfileRequest request(String firstName) {
        return new CustomerProfileRequest(firstName, "Customer", null, null, null, null, null);
    }
}
