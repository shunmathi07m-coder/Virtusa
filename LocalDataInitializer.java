package com.virtusa.dispute.auth.local;

import com.virtusa.dispute.auth.entity.AppUser;
import com.virtusa.dispute.auth.entity.Customer;
import com.virtusa.dispute.auth.entity.Role;
import com.virtusa.dispute.auth.repository.AppUserRepository;
import com.virtusa.dispute.auth.repository.CustomerRepository;
import com.virtusa.dispute.auth.repository.RoleRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("local")
public class LocalDataInitializer implements ApplicationRunner {

    private final AppUserRepository appUserRepository;
    private final CustomerRepository customerRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final String analystEmail;
    private final String analystPassword;
    private final String customerEmail;
    private final String customerPassword;

    public LocalDataInitializer(
            AppUserRepository appUserRepository,
            CustomerRepository customerRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            @Value("${local.dev.analyst.email}") String analystEmail,
            @Value("${local.dev.analyst.password}") String analystPassword,
            @Value("${local.dev.customer.email}") String customerEmail,
            @Value("${local.dev.customer.password}") String customerPassword) {
        this.appUserRepository = appUserRepository;
        this.customerRepository = customerRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.analystEmail = analystEmail;
        this.analystPassword = analystPassword;
        this.customerEmail = customerEmail;
        this.customerPassword = customerPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Role customerRole = ensureRole("CUSTOMER");
        Role analystRole = ensureRole("ANALYST");
        ensureRole("ADMIN");

        AppUser analyst = appUserRepository.findByEmailIgnoreCase(analystEmail)
                .orElseGet(() -> new AppUser(
                        "local-analyst",
                        analystEmail,
                        passwordEncoder.encode(analystPassword)));

        analyst.getRoles().add(customerRole);
        analyst.getRoles().add(analystRole);
        AppUser savedAnalyst = appUserRepository.saveAndFlush(analyst);

        if (customerRepository.findByAppUserId(savedAnalyst.getId()).isEmpty()) {
            customerRepository.saveAndFlush(new Customer(
                    "LOCAL-ANALYST",
                    "Local Analyst",
                    analystEmail,
                    null,
                    null,
                    null,
                    savedAnalyst));
        }

        AppUser customer = appUserRepository.findByEmailIgnoreCase(customerEmail)
                .orElseGet(() -> new AppUser(
                        "local-customer",
                        customerEmail,
                        passwordEncoder.encode(customerPassword)));
        customer.getRoles().add(customerRole);
        AppUser savedCustomer = appUserRepository.saveAndFlush(customer);

        if (customerRepository.findByAppUserId(savedCustomer.getId()).isEmpty()) {
            customerRepository.saveAndFlush(new Customer(
                    "LOCAL-CUSTOMER",
                    "Local Customer",
                    customerEmail,
                    null,
                    null,
                    null,
                    savedCustomer));
        }
    }

    private Role ensureRole(String roleName) {
        return roleRepository.findByName(roleName)
                .orElseGet(() -> roleRepository.saveAndFlush(new Role(roleName)));
    }
}
