package io.github.yubrajsahoo.vision.expensecoreapi.unit.mapper;

import io.github.yubrajsahoo.vision.expensecoreapi.annotation.UnitTest;
import io.github.yubrajsahoo.vision.expensecoreapi.dto.VisionExpenseResponse;
import io.github.yubrajsahoo.vision.expensecoreapi.entity.Expense;
import io.github.yubrajsahoo.vision.expensecoreapi.helper.DataBuilder;
import io.github.yubrajsahoo.vision.expensecoreapi.mapper.ExpenseMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mapstruct.factory.Mappers;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Offline unit tests for MapStruct-generated {@link ExpenseMapper} using fixtures
 * loaded through {@link DataBuilder}.
 *
 * @author Yubraj Sahoo
 * @since 2026-12-27
 */
@UnitTest
class ExpenseMapperTest {

    private final ExpenseMapper expenseMapper = Mappers.getMapper(ExpenseMapper.class);

    /**
     * Verifies that {@link ExpenseMapper#toEntity} returns {@code null} when given {@code null}.
     */
    @Test
    void toEntityReturnsNullWhenResponseIsNull() {
        assertThat(expenseMapper.toEntity(null)).isNull();
    }

    /**
     * Verifies that all domain fields map cleanly (including padded ISO dates) while
     * generated ID and audit timestamp fields remain ignored.
     */
    @Test
    void toEntityMapsAllFieldsAndIgnoresAuditAndIdFields() {
        VisionExpenseResponse response = DataBuilder.readJson(
                "vision-expense-financial-padded-date.json", VisionExpenseResponse.class);

        Expense entity = expenseMapper.toEntity(response);

        assertThat(entity.getId()).isNull();
        assertThat(entity.getCreatedAt()).isNull();
        assertThat(entity.getUpdatedAt()).isNull();
        assertThat(entity.getMerchantName()).isEqualTo("Sample Store");
        assertThat(entity.getAmount()).isEqualByComparingTo(new BigDecimal("250.00"));
        assertThat(entity.getTransactionDate()).isEqualTo(LocalDate.of(2026, 11, 18));
        assertThat(entity.getPaymentMethod()).isEqualTo("UPI");
        assertThat(entity.getUtrNumber()).isEqualTo("123456789012");
    }

    /**
     * Verifies that null, empty, blank, or malformed date strings map to a {@code null}
     * {@code transactionDate}.
     *
     * @param fixtureFile JSON fixture filename under {@code src/test/resources/json}
     */
    @ParameterizedTest
    @ValueSource(strings = {
            "vision-expense-date-null.json",
            "vision-expense-date-empty.json",
            "vision-expense-date-blank.json",
            "vision-expense-date-invalid.json"
    })
    void toEntityMapsBlankOrInvalidDateToNull(String fixtureFile) {
        VisionExpenseResponse response = DataBuilder.readJson(fixtureFile, VisionExpenseResponse.class);

        Expense entity = expenseMapper.toEntity(response);

        assertThat(entity.getTransactionDate()).isNull();
    }
}
