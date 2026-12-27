package io.github.yubrajsahoo.vision.expensecoreapi.unit.entity;

import io.github.yubrajsahoo.vision.expensecoreapi.annotation.UnitTest;
import io.github.yubrajsahoo.vision.expensecoreapi.entity.Expense;
import io.github.yubrajsahoo.vision.expensecoreapi.helper.DataBuilder;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Offline unit tests for {@link Expense} entity lifecycle callbacks using fixtures
 * loaded through {@link DataBuilder}.
 *
 * @author Yubraj Sahoo
 * @since 2026-12-27
 */
@UnitTest
class ExpenseTest {

    /**
     * Verifies that {@link Expense#onCreate()} initializes {@code createdAt} and
     * {@code updatedAt} to the same non-null instant.
     */
    @Test
    void onCreateInitializesCreatedAtAndUpdatedAt() {
        Expense expense = DataBuilder.readJson("expense-entity.json", Expense.class);

        expense.onCreate();

        assertThat(expense.getCreatedAt()).isNotNull();
        assertThat(expense.getUpdatedAt()).isEqualTo(expense.getCreatedAt());
    }

    /**
     * Verifies that {@link Expense#onUpdate()} advances {@code updatedAt} while
     * leaving {@code createdAt} unchanged.
     */
    @Test
    void onUpdateRefreshesUpdatedAtWithoutChangingCreatedAt() {
        Expense expense = DataBuilder.readJson("expense-entity-with-timestamps.json", Expense.class);
        Instant initial = expense.getCreatedAt();

        expense.onUpdate();

        assertThat(expense.getCreatedAt()).isEqualTo(initial);
        assertThat(expense.getUpdatedAt()).isAfter(initial);
    }
}
