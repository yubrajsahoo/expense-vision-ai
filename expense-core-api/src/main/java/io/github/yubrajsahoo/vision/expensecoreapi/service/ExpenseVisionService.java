package io.github.yubrajsahoo.vision.expensecoreapi.service;

import io.github.yubrajsahoo.vision.expensecoreapi.dto.ExpenseExtractionResponse;
import io.github.yubrajsahoo.vision.expensecoreapi.exception.VisionServiceException;
import org.springframework.web.multipart.MultipartFile;

/**
 * Service contract for validating receipt or UPI screenshot uploads and extracting
 * structured expense data via {@code expense-vision-service}.
 *
 * @author Yubraj Sahoo
 * @since 2026-12-27
 */
public interface ExpenseVisionService {

    /**
     * Validates the uploaded image (non-empty payload, allowed MIME type, magic-byte
     * signature, and configured size limit), delegates extraction to
     * {@code expense-vision-service}, validates extracted field bounds, and persists
     * the mapped expense when {@code isFinancial} is {@code true}.
     *
     * @param image uploaded receipt or UPI screenshot file
     * @return structured expense extraction response including saved metadata when financial
     * @throws VisionServiceException if validation fails or the downstream vision service call fails
     */
    ExpenseExtractionResponse processExpenseImage(MultipartFile image);
}
