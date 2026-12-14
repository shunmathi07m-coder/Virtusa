package com.virtusa.dispute.auth.repository;

import com.virtusa.dispute.auth.entity.Customer;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerRepository extends JpaRepository<Customer, Long> {
    Optional<Customer> findByAppUserId(Long appUserId);

    Optional<Customer> findByAppUser_EmailIgnoreCase(String email);
}
