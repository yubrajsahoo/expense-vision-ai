package io.github.yubrajsahoo.vision.expensecoreapi.integration.repository;

import io.github.yubrajsahoo.vision.expensecoreapi.annotation.IntegrationTest;
import io.github.yubrajsahoo.vision.expensecoreapi.entity.Expense;
import io.github.yubrajsahoo.vision.expensecoreapi.helper.DataBuilder;
import io.github.yubrajsahoo.vision.expensecoreapi.repository.ExpenseRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Integration tests verifying real JPA persistence, UUID generation, and audit
 * timestamp callbacks for {@link ExpenseRepository} against H2 in PostgreSQL mode,
 * saving persisted entity JSON under {@code src/test/resources/output/repository}.
 *
 * @author Yubraj Sahoo
 * @since 2026-12-27
 */
@IntegrationTest
class ExpenseRepositoryIntegrationTest {

    @Autowired
    private ExpenseRepository expenseRepository;

    /**
     * Clears persisted expenses before each test to keep repository assertions isolated.
     */
    @BeforeEach
    void setUp() {
        expenseRepository.deleteAll();
    }

    /**
     * Verifies that saving and reloading an {@link Expense} generates its UUID, populates
     * matching audit timestamps, and writes the persisted entity JSON to disk.
     */
    @Test
    void saveAndFindByIdPersistsExpenseAndPopulatesAuditTimestamps() {
        Expense fixture = DataBuilder.readJson("expense-entity.json", Expense.class);

        Expense saved = expenseRepository.saveAndFlush(fixture);
        Optional<Expense> found = expenseRepository.findById(saved.getId());
        Path outputFile = DataBuilder.writeOutputJson("repository/saved-expense.json", found.orElseThrow());

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isEqualTo(saved.getCreatedAt());
        assertThat(found).isPresent();
        assertThat(found.get().getMerchantName()).isEqualTo(fixture.getMerchantName());
        assertThat(found.get().getAmount()).isEqualByComparingTo(fixture.getAmount());
        assertThat(Files.exists(outputFile)).isTrue();
    }

    /**
     * Verifies that the Flyway {@code chk_expenses_amount_non_negative} check constraint
     * rejects negative amounts at the database layer.
     */
    @Test
    void saveAndFlushRejectsNegativeAmountViaFlywayCheckConstraint() {
        Expense negativeExpense = Expense.builder()
                .merchantName("Refund Test")
                .amount(new BigDecimal("-1.00"))
                .build();

        assertThatThrownBy(() -> expenseRepository.saveAndFlush(negativeExpense))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
