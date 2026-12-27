package com.makhlouk.ebank.account.config;

import com.makhlouk.ebank.account.entities.BankAccount;
import com.makhlouk.ebank.account.enums.AccountType;
import com.makhlouk.ebank.account.repositories.BankAccountRepository;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.LocalDate;
import java.util.List;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "account.demo-seed-enabled", havingValue = "true")
class DemoAccounts {

    @Bean
    ApplicationRunner seedDemoAccounts(BankAccountRepository accounts) {
        return args -> {
            for (long customerId : List.of(101L, 102L)) {
                for (AccountType type : AccountType.values()) {
                    String accountId = "DEMO-%d-%s".formatted(customerId, type);
                    if (!accounts.existsById(accountId)) {
                        accounts.save(BankAccount.builder()
                                .accountId(accountId)
                                .currency("MAD")
                                .balance(customerId * 125.0)
                                .createAt(LocalDate.now())
                                .type(type)
                                .customerId(customerId)
                                .build());
                    }
                }
            }
        };
    }
}
