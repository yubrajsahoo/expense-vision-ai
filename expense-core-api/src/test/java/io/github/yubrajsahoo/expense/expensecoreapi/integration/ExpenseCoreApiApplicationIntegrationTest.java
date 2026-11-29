package io.github.yubrajsahoo.expense.expensecoreapi.integration;

import io.github.yubrajsahoo.expense.expensecoreapi.annotation.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration tests verifying full Spring Boot context startup and H2 datasource connectivity.
 *
 * @author Yubraj Sahoo
 * @since 2026-11-30
 */
@IntegrationTest
@SpringBootTest
class ExpenseCoreApiApplicationIntegrationTest {

    @Autowired
    private DataSource dataSource;

    @Test
    void contextLoads() throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            assertThat(connection.isValid(2)).isTrue();
            assertThat(connection.getMetaData().getDatabaseProductName()).isEqualTo("H2");
        }
    }
}
