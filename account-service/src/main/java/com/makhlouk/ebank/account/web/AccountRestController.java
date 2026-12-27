package com.makhlouk.ebank.account.web;

import com.makhlouk.ebank.account.clients.CustomerRestClient;
import com.makhlouk.ebank.account.entities.BankAccount;
import com.makhlouk.ebank.account.model.Customer;
import com.makhlouk.ebank.account.repositories.BankAccountRepository;
import feign.FeignException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/accounts")
public class AccountRestController {

    private final BankAccountRepository accounts;
    private final CustomerRestClient customers;

    public AccountRestController(BankAccountRepository accounts, CustomerRestClient customers) {
        this.accounts = accounts;
        this.customers = customers;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADVISOR')")
    public List<BankAccount> list() {
        Map<Long, Customer> profiles = new HashMap<>();
        List<BankAccount> result = accounts.findAll();
        result.forEach(account -> account.setCustomer(
                profiles.computeIfAbsent(account.getCustomerId(), customers::findCustomerById)));
        return result;
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('CLIENT')")
    public List<BankAccount> currentAccounts() {
        try {
            return accounts.findByCustomerId(customers.currentCustomer().getId());
        } catch (FeignException.NotFound failure) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Profil client introuvable", failure);
        } catch (FeignException failure) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Service client indisponible", failure);
        }
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADVISOR')")
    public BankAccount find(@PathVariable String id) {
        BankAccount account = accounts.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Compte introuvable"));
        account.setCustomer(customers.findCustomerById(account.getCustomerId()));
        return account;
    }
}
