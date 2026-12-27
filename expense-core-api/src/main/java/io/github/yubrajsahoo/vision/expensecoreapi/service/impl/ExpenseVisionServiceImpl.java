package io.github.yubrajsahoo.vision.expensecoreapi.service.impl;

import io.github.yubrajsahoo.vision.expensecoreapi.client.VisionClientService;
import io.github.yubrajsahoo.vision.expensecoreapi.constants.VisionConstants;
import io.github.yubrajsahoo.vision.expensecoreapi.dto.VisionExpenseResponse;
import io.github.yubrajsahoo.vision.expensecoreapi.exception.VisionServiceException;
import io.github.yubrajsahoo.vision.expensecoreapi.mapper.ExpenseMapper;
import io.github.yubrajsahoo.vision.expensecoreapi.repository.ExpenseRepository;
import io.github.yubrajsahoo.vision.expensecoreapi.service.ExpenseVisionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.Locale;

/**
 * Validates uploaded receipt images, forwards them directly to {@link VisionClientService},
 * and persists extracted financial expenses via {@link ExpenseMapper} and {@link ExpenseRepository}.
 *
 * @author Yubraj Sahoo
 * @since 2026-12-27
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ExpenseVisionServiceImpl implements ExpenseVisionService {

    private final VisionClientService visionClientService;
    private final ExpenseRepository expenseRepository;
    private final ExpenseMapper expenseMapper;

    @Override
    public VisionExpenseResponse processExpenseImage(MultipartFile image) {
        validateImage(image);

        VisionExpenseResponse response = visionClientService.processExpenseImage(image);
        if (response.isFinancial()) {
            expenseRepository.save(expenseMapper.toEntity(response));
        }
        log.info("Expense image processed (isFinancial={})", response.isFinancial());
        return response;
    }

    private void validateImage(MultipartFile image) {
        if (image == null || image.isEmpty()) {
            throw new VisionServiceException("Image file must not be empty.", HttpStatus.BAD_REQUEST);
        }
        String contentType = image.getContentType();
        if (contentType == null || contentType.isBlank()) {
            throw new VisionServiceException("Image content type must not be blank.", HttpStatus.BAD_REQUEST);
        }
        String normalized = contentType.trim().toLowerCase(Locale.ROOT);
        if (!VisionConstants.ALLOWED_CONTENT_TYPES.containsKey(normalized)) {
            throw new VisionServiceException("Unsupported image content type.", HttpStatus.BAD_REQUEST);
        }
        if (image.getSize() > VisionConstants.MAX_FILE_SIZE_BYTES) {
            throw new VisionServiceException("Image file exceeds maximum allowed size of 10 MB.", HttpStatus.BAD_REQUEST);
        }
    }
}
