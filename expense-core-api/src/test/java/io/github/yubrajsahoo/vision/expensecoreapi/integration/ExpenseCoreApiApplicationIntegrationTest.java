package io.github.yubrajsahoo.vision.expensecoreapi.integration;

import io.github.yubrajsahoo.vision.expensecoreapi.annotation.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration tests verifying full Spring Boot context startup and H2 datasource connectivity.
 *
 * @author Yubraj Sahoo
 * @since 2026-12-17
 */
@IntegrationTest
class ExpenseCoreApiApplicationIntegrationTest {

    @Autowired
    private DataSource dataSource;

    /**
     * Verifies that the Spring context starts and opens a valid H2 database connection.
     *
     * @throws SQLException if obtaining or inspecting the database connection fails
     */
    @Test
    void contextLoads() throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            assertThat(connection.isValid(2)).isTrue();
            assertThat(connection.getMetaData().getDatabaseProductName()).isEqualTo("H2");
        }
    }
}
