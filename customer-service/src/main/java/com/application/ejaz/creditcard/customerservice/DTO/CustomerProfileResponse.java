package com.application.ejaz.creditcard.customerservice.DTO;

import com.application.ejaz.creditcard.customerservice.entity.Customer;

import java.time.LocalDateTime;

public record CustomerProfileResponse(

        Long id,
        String firstName,
        String lastName,
        String email,
        String mobileNumber,
        String address,
        String city,
        String state,
        String pincode,
        boolean active,
        LocalDateTime createdAt,
        LocalDateTime updatedAt

) {

    public static CustomerProfileResponse from(Customer customer) {

        return new CustomerProfileResponse(
                customer.getId(),
                customer.getFirstName(),
                customer.getLastName(),
                customer.getEmail(),
                customer.getMobileNumber(),
                customer.getAddress(),
                customer.getCity(),
                customer.getState(),
                customer.getPincode(),
                customer.isActive(),
                customer.getCreatedAt(),
                customer.getUpdatedAt()
        );
    }
}