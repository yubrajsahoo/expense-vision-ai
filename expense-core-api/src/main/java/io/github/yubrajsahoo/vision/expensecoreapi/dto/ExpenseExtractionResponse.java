package io.github.yubrajsahoo.vision.expensecoreapi.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * API response contract returned by {@code POST /api/v1/expenses/extract}, combining
 * extracted receipt fields with persistence metadata when saved as an expense.
 *
 * @param id            persisted expense identifier, or {@code null} when not financial
 * @param isFinancial   whether the uploaded image is a valid receipt or UPI screenshot
 * @param merchantName  extracted merchant or recipient name, if present
 * @param amount        total transaction or receipt amount, if identified
 * @param date          transaction date in {@code YYYY-MM-DD} format, if identified
 * @param paymentMethod payment method used (e.g., {@code UPI}, {@code Card}, {@code Cash})
 * @param utrNumber     UPI Unique Transaction Reference number, if present
 * @param createdAt     UTC creation timestamp when persisted, or {@code null} when not financial
 * @param updatedAt     UTC last-update timestamp when persisted, or {@code null} when not financial
 * @author Yubraj Sahoo
 * @since 2026-12-27
 */
public record ExpenseExtractionResponse(
        UUID id,
        @JsonProperty("is_financial") boolean isFinancial,
        @JsonProperty("merchant_name") String merchantName,
        BigDecimal amount,
        String date,
        @JsonProperty("payment_method") String paymentMethod,
        @JsonProperty("utr_number") String utrNumber,
        @JsonProperty("created_at") Instant createdAt,
        @JsonProperty("updated_at") Instant updatedAt
) {
}
