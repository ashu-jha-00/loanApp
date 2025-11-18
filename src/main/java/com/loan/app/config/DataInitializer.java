package com.loan.app.config;

import com.loan.app.entities.Customer;
import com.loan.app.repositories.CustomerRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Initialize some sample customers for testing
 */
@Component
@Profile({"docker" , "local"})
public class DataInitializer implements CommandLineRunner {

    @Autowired
    private CustomerRepository customerRepository;

    @Override
    public void run(String... args) throws Exception {
        // Create sample customers if they don't exist
        if (customerRepository.count() == 0) {
            Customer customer1 = new Customer("CUST001", "John Doe", "john.doe@example.com");
            Customer customer2 = new Customer("CUST002", "Jane Smith", "jane.smith@example.com");
            Customer customer3 = new Customer("CUST003", "Robert Johnson", "robert.j@example.com");

            customerRepository.save(customer1);
            customerRepository.save(customer2);
            customerRepository.save(customer3);

            System.out.println("✓ Sample customers created successfully!");
            System.out.println("  - CUST001: John Doe");
            System.out.println("  - CUST002: Jane Smith");
            System.out.println("  - CUST003: Robert Johnson");
        }
    }
}

