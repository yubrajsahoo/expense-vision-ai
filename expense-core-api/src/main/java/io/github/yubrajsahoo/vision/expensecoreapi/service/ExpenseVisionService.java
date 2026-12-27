package io.github.yubrajsahoo.vision.expensecoreapi.service;

import io.github.yubrajsahoo.vision.expensecoreapi.dto.VisionExpenseResponse;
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
     * Validates and sanitizes the uploaded image file before delegating extraction
     * to {@code expense-vision-service}.
     *
     * @param image uploaded receipt or UPI screenshot file
     * @return structured expense extraction response
     * @throws VisionServiceException if validation fails, the file cannot be read,
     *                                or the downstream vision service call fails
     */
    VisionExpenseResponse processExpenseImage(MultipartFile image);
}
