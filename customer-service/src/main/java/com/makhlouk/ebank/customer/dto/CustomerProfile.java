package com.makhlouk.ebank.customer.dto;

import com.makhlouk.ebank.customer.entities.Customer;

public record CustomerProfile(Long id, String username, String firstName, String lastName, String email) {

    public static CustomerProfile from(Customer customer) {
        return new CustomerProfile(customer.getId(), customer.getUsername(),
                customer.getFirstName(), customer.getLastName(), customer.getEmail());
    }
}
