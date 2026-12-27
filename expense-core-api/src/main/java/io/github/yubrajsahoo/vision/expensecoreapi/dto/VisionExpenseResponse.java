package io.github.yubrajsahoo.vision.expensecoreapi.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

/**
 * Response contract returned by {@code POST /api/v1/expense} on {@code expense-vision-service}.
 *
 * @param isFinancial   whether the uploaded image is a valid receipt or UPI screenshot
 * @param merchantName  extracted merchant or recipient name, if present
 * @param amount        total transaction or receipt amount, if identified
 * @param date          transaction date in {@code YYYY-MM-DD} format, if identified
 * @param paymentMethod payment method used (e.g., {@code UPI}, {@code Card}, {@code Cash})
 * @param utrNumber     UPI Unique Transaction Reference number, if present
 * @author Yubraj Sahoo
 * @since 2026-12-27
 */
public record VisionExpenseResponse(
        @JsonProperty("is_financial") boolean isFinancial,
        @JsonProperty("merchant_name") String merchantName,
        BigDecimal amount,
        String date,
        @JsonProperty("payment_method") String paymentMethod,
        @JsonProperty("utr_number") String utrNumber
) {
}
