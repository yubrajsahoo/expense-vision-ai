package io.github.yubrajsahoo.vision.expensecoreapi.controller;

import io.github.yubrajsahoo.vision.expensecoreapi.constants.VisionConstants;
import io.github.yubrajsahoo.vision.expensecoreapi.dto.ExpenseExtractionResponse;
import io.github.yubrajsahoo.vision.expensecoreapi.service.ExpenseVisionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * REST controller exposing expense receipt image extraction endpoints.
 *
 * @author Yubraj Sahoo
 * @since 2026-12-27
 */
@Tag(name = "Expense Vision", description = "Receipt and UPI screenshot expense extraction")
@RestController
@RequestMapping("/api/v1/expenses")
@RequiredArgsConstructor
public class ExpenseVisionController {

    private final ExpenseVisionService expenseVisionService;

    /**
     * Accepts a receipt or UPI screenshot upload, delegates validation, extraction,
     * and persistence to {@link ExpenseVisionService}, and returns the extracted data.
     *
     * @param image uploaded image file ({@code image/png}, {@code image/jpeg}, {@code image/jpg}, or {@code image/webp})
     * @return {@code 200 OK} containing the structured {@link ExpenseExtractionResponse}
     */
    @Operation(summary = "Extract expense data from a receipt or UPI screenshot")
    @PostMapping(
            value = "/extract",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<ExpenseExtractionResponse> extractExpense(
            @RequestParam(VisionConstants.IMAGE_PART_NAME) MultipartFile image
    ) {
        return ResponseEntity.ok(expenseVisionService.processExpenseImage(image));
    }
}
