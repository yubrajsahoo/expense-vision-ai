package io.github.yubrajsahoo.expense.expensecoreapi;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point for the Expense Core API Spring Boot application.
 *
 * @author Yubraj Sahoo
 * @since 2026-11-30
 */
@SpringBootApplication
public class ExpenseCoreApiApplication {

    /**
     * Bootstraps and launches the Expense Core API Spring context.
     *
     * @param args command-line arguments passed to the application
     */
    public static void main(String[] args) {
        SpringApplication.run(ExpenseCoreApiApplication.class, args);
    }

}
