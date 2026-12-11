package org.t13.app.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.t13.app.entity.Customer;

import java.util.Optional;

public interface CustomerRepository extends JpaRepository<Customer, Long> {
    Optional<Customer> findByEmail(String email);
}
