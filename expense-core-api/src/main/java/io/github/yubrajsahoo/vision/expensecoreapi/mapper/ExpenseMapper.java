package io.github.yubrajsahoo.vision.expensecoreapi.mapper;

import io.github.yubrajsahoo.vision.expensecoreapi.dto.VisionExpenseResponse;
import io.github.yubrajsahoo.vision.expensecoreapi.entity.Expense;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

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
            return null;
        }
    }
}
