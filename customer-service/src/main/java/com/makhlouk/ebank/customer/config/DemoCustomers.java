package com.makhlouk.ebank.customer.config;

import com.makhlouk.ebank.customer.entities.Customer;
import com.makhlouk.ebank.customer.repositories.CustomerRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "customer.demo-seed-enabled", havingValue = "true")
class DemoCustomers {

    @Bean
    ApplicationRunner seedDemoProfiles(
            CustomerRepository customers,
            @Value("${DEMO_CLIENT_USERNAME:credit-client}") String primaryUsername,
            @Value("${DEMO_SECOND_CLIENT_USERNAME:second-client}") String secondaryUsername) {
        var profiles = List.of(
                new Customer(101L, "57c3561a-cb6a-4a90-b68e-14355ab80dc1",
                        primaryUsername, "Meryem", "Amrani", "meryem@example.test"),
                new Customer(102L, "6ae74969-78e2-44ec-aeb9-ad105bd7a232",
                        secondaryUsername, "Ilyas", "Bennani", "ilyas@example.test"));
        return args -> profiles.stream()
                .filter(profile -> !customers.existsById(profile.getId()))
                .forEach(customers::save);
    }
}
