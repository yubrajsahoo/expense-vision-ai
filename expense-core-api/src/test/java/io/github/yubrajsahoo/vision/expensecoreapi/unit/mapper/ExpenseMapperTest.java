package io.github.yubrajsahoo.vision.expensecoreapi.unit.mapper;

import io.github.yubrajsahoo.vision.expensecoreapi.annotation.UnitTest;
import io.github.yubrajsahoo.vision.expensecoreapi.dto.ExpenseExtractionResponse;
import io.github.yubrajsahoo.vision.expensecoreapi.dto.VisionExpenseResponse;
import io.github.yubrajsahoo.vision.expensecoreapi.entity.Expense;
import io.github.yubrajsahoo.vision.expensecoreapi.helper.DataBuilder;
import io.github.yubrajsahoo.vision.expensecoreapi.mapper.ExpenseMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mapstruct.factory.Mappers;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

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

    /**
     * Verifies that {@link ExpenseMapper#toExtractionResponse} combines vision fields
     * with saved entity metadata, leaves metadata null when no entity is saved, and
     * returns {@code null} when both arguments are {@code null}.
     */
    @Test
    void toExtractionResponseMapsVisionAndOptionalSavedExpense() {
        VisionExpenseResponse vision = DataBuilder.readJson(
                "vision-expense-financial.json", VisionExpenseResponse.class);
        UUID id = UUID.fromString("00000000-0000-0000-0000-000000000099");
        Instant createdAt = Instant.parse("2026-12-27T08:00:00Z");
        Instant updatedAt = Instant.parse("2026-12-27T09:00:00Z");
        Expense saved = Expense.builder().id(id).createdAt(createdAt).updatedAt(updatedAt).build();

        ExpenseExtractionResponse combined = expenseMapper.toExtractionResponse(vision, saved);
        assertThat(combined.id()).isEqualTo(id);
        assertThat(combined.isFinancial()).isTrue();
        assertThat(combined.merchantName()).isEqualTo(vision.merchantName());
        assertThat(combined.amount()).isEqualByComparingTo(vision.amount());
        assertThat(combined.date()).isEqualTo(vision.date());
        assertThat(combined.paymentMethod()).isEqualTo(vision.paymentMethod());
        assertThat(combined.utrNumber()).isEqualTo(vision.utrNumber());
        assertThat(combined.createdAt()).isEqualTo(createdAt);
        assertThat(combined.updatedAt()).isEqualTo(updatedAt);

        ExpenseExtractionResponse withoutEntity = expenseMapper.toExtractionResponse(vision, null);
        assertThat(withoutEntity.id()).isNull();
        assertThat(withoutEntity.createdAt()).isNull();
        assertThat(withoutEntity.updatedAt()).isNull();
        assertThat(withoutEntity.merchantName()).isEqualTo(vision.merchantName());

        assertThat(expenseMapper.toExtractionResponse(null, null)).isNull();
    }
}
