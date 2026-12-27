package com.makhlouk.ebank.customer.repositories;

import com.makhlouk.ebank.customer.entities.Customer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    Optional<Customer> findBySubject(String subject);
}
