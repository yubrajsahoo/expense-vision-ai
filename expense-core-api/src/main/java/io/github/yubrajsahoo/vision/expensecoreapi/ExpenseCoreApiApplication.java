package io.github.yubrajsahoo.vision.expensecoreapi;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Application entry point for the Expense Core API.
 *
 * @author Yubraj Sahoo
 * @since 2026-12-17
 */
@SpringBootApplication
public class ExpenseCoreApiApplication {

    /**
     * Bootstraps and starts the Spring Boot application.
     *
     * @param args command-line arguments passed to the application
     */
    public static void main(String[] args) {
        SpringApplication.run(ExpenseCoreApiApplication.class, args);
    }

}
