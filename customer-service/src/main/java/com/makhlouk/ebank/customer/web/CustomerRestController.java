package com.makhlouk.ebank.customer.web;

import com.makhlouk.ebank.customer.dto.CustomerProfile;
import com.makhlouk.ebank.customer.repositories.CustomerRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/customers")
public class CustomerRestController {

    private final CustomerRepository customers;

    public CustomerRestController(CustomerRepository customers) {
        this.customers = customers;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADVISOR')")
    public List<CustomerProfile> list() {
        return customers.findAll().stream().map(CustomerProfile::from).toList();
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('CLIENT')")
    public CustomerProfile currentProfile(@AuthenticationPrincipal Jwt token) {
        return customers.findBySubject(token.getSubject()).map(CustomerProfile::from)
                .orElseThrow(CustomerRestController::missingProfile);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADVISOR')")
    public CustomerProfile find(@PathVariable Long id) {
        return customers.findById(id).map(CustomerProfile::from)
                .orElseThrow(CustomerRestController::missingProfile);
    }

    private static ResponseStatusException missingProfile() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Profil client introuvable");
    }
}
