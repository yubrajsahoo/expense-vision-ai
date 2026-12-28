package io.github.yubrajsahoo.vision.expensecoreapi.mapper;

import io.github.yubrajsahoo.vision.expensecoreapi.dto.ExpenseExtractionResponse;
import io.github.yubrajsahoo.vision.expensecoreapi.dto.VisionExpenseResponse;
import io.github.yubrajsahoo.vision.expensecoreapi.entity.Expense;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * MapStruct mapper converting vision extraction DTOs into persistent {@link Expense} entities.
 *
 * @author Yubraj Sahoo
 * @since 2026-12-27
 */
@Mapper(componentModel = "spring")
public interface ExpenseMapper {

    /**
     * Maps a {@link VisionExpenseResponse} into a new {@link Expense} entity.
     *
     * @param response extracted expense DTO returned by {@code expense-vision-service}
     * @return mapped {@link Expense} entity, or {@code null} when {@code response} is {@code null}
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "transactionDate", source = "date", qualifiedByName = "parseTransactionDate")
    Expense toEntity(VisionExpenseResponse response);

    /**
     * Combines a {@link VisionExpenseResponse} with an optional persisted {@link Expense}
     * entity into an {@link ExpenseExtractionResponse}.
     *
     * @param visionResponse extracted expense DTO returned by {@code expense-vision-service}
     * @param savedExpense   persisted expense entity, or {@code null} when not financial
     * @return combined API response DTO, or {@code null} when both inputs are {@code null}
     */
    @Mapping(target = "id", source = "savedExpense.id")
    @Mapping(target = "isFinancial", source = "visionResponse.isFinancial")
    @Mapping(target = "merchantName", source = "visionResponse.merchantName")
    @Mapping(target = "amount", source = "visionResponse.amount")
    @Mapping(target = "date", source = "visionResponse.date")
    @Mapping(target = "paymentMethod", source = "visionResponse.paymentMethod")
    @Mapping(target = "utrNumber", source = "visionResponse.utrNumber")
    @Mapping(target = "createdAt", source = "savedExpense.createdAt")
    @Mapping(target = "updatedAt", source = "savedExpense.updatedAt")
    ExpenseExtractionResponse toExtractionResponse(VisionExpenseResponse visionResponse, Expense savedExpense);

    /**
     * Safely parses an ISO-8601 date string into a {@link LocalDate}, returning {@code null}
     * if blank or malformed.
     *
     * @param rawDate raw date string from the vision response
     * @return parsed {@link LocalDate}, or {@code null} if unavailable or invalid
     */
    @Named("parseTransactionDate")
    default LocalDate parseTransactionDate(String rawDate) {
        if (rawDate == null || rawDate.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(rawDate.trim());
        } catch (DateTimeParseException ex) {
            LoggerFactory.getLogger(ExpenseMapper.class)
                    .warn("Ignoring invalid transaction date format from vision service");
            return null;
        }
    }
}
