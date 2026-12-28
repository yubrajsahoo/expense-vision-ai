package io.github.yubrajsahoo.vision.expensecoreapi.service.impl;

import io.github.yubrajsahoo.vision.expensecoreapi.client.VisionClientService;
import io.github.yubrajsahoo.vision.expensecoreapi.constants.VisionConstants;
import io.github.yubrajsahoo.vision.expensecoreapi.dto.ExpenseExtractionResponse;
import io.github.yubrajsahoo.vision.expensecoreapi.dto.VisionExpenseResponse;
import io.github.yubrajsahoo.vision.expensecoreapi.entity.Expense;
import io.github.yubrajsahoo.vision.expensecoreapi.exception.VisionServiceException;
import io.github.yubrajsahoo.vision.expensecoreapi.mapper.ExpenseMapper;
import io.github.yubrajsahoo.vision.expensecoreapi.repository.ExpenseRepository;
import io.github.yubrajsahoo.vision.expensecoreapi.service.ExpenseVisionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.unit.DataSize;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;

/**
 * Validates uploaded receipt images, forwards them directly to {@link VisionClientService},
 * checks extracted field bounds, and persists financial expenses via {@link ExpenseMapper}
 * and {@link ExpenseRepository}.
 *
 * @author Yubraj Sahoo
 * @since 2026-12-27
 */
@Slf4j
@Service
public class ExpenseVisionServiceImpl implements ExpenseVisionService {

    private final VisionClientService visionClientService;
    private final ExpenseRepository expenseRepository;
    private final ExpenseMapper expenseMapper;
    private final DataSize maxFileSize;

    /**
     * Constructs the service with its external client, persistence, mapping, and upload-limit dependencies.
     *
     * @param visionClientService client invoking {@code expense-vision-service}
     * @param expenseRepository   repository storing extracted {@link Expense} records
     * @param expenseMapper       mapper converting vision DTOs into JPA entities
     * @param maxFileSize         configured {@code spring.servlet.multipart.max-file-size} limit
     */
    public ExpenseVisionServiceImpl(
            VisionClientService visionClientService,
            ExpenseRepository expenseRepository,
            ExpenseMapper expenseMapper,
            @Value("${spring.servlet.multipart.max-file-size:10MB}") DataSize maxFileSize
    ) {
        this.visionClientService = visionClientService;
        this.expenseRepository = expenseRepository;
        this.expenseMapper = expenseMapper;
        this.maxFileSize = maxFileSize;
    }

    /**
     * Validates the uploaded image, forwards it to {@link VisionClientService}, checks
     * extracted field constraints, and saves the mapped {@link Expense} when financial.
     *
     * @param image uploaded receipt or UPI screenshot file
     * @return structured extraction response including saved ID and timestamps when financial
     * @throws VisionServiceException if validation fails, downstream fields exceed bounds,
     *                                or the vision service call fails
     */
    @Override
    public ExpenseExtractionResponse processExpenseImage(MultipartFile image) {
        validateImage(image);

        VisionExpenseResponse response = visionClientService.processExpenseImage(image);
        if (response.isFinancial()) {
            validateExtractedResponse(response);
            Expense saved = expenseRepository.save(expenseMapper.toEntity(response));
            log.info("Expense image processed (isFinancial=true, expenseId={})", saved.getId());
            return expenseMapper.toExtractionResponse(response, saved);
        }
        log.info("Expense image processed (isFinancial=false)");
        return expenseMapper.toExtractionResponse(response, null);
    }

    /**
     * Verifies that the uploaded file is non-empty, declares an allowed image MIME
     * type, does not exceed {@code maxFileSize}, and matches the expected magic bytes.
     *
     * @param image uploaded multipart file to validate
     * @throws VisionServiceException with {@code 400} or {@code 413} if any constraint is violated
     */
    private void validateImage(MultipartFile image) {
        if (image == null || image.isEmpty()) {
            throw new VisionServiceException("Image file must not be empty.", HttpStatus.BAD_REQUEST);
        }
        String baseContentType = VisionConstants.parseBaseContentType(image.getContentType());
        if (!VisionConstants.ALLOWED_CONTENT_TYPES.containsKey(baseContentType)) {
            throw new VisionServiceException("Unsupported image content type.", HttpStatus.BAD_REQUEST);
        }
        if (image.getSize() > maxFileSize.toBytes()) {
            throw new VisionServiceException(
                    VisionConstants.maxFileSizeExceededMessage(maxFileSize),
                    HttpStatus.CONTENT_TOO_LARGE
            );
        }
        validateMagicBytes(image, baseContentType);
    }

    /**
     * Reads up to 12 header bytes from the uploaded file and confirms they match the
     * declared image MIME type.
     *
     * @param image           uploaded multipart file
     * @param baseContentType normalized lowercase MIME type
     * @throws VisionServiceException with {@code 400 Bad Request} on read error or signature mismatch
     */
    private void validateMagicBytes(MultipartFile image, String baseContentType) {
        byte[] header;
        try (InputStream inputStream = image.getInputStream()) {
            header = inputStream.readNBytes(VisionConstants.MAX_HEADER_BYTES);
        } catch (IOException ex) {
            throw new VisionServiceException("Unable to read uploaded image file.", HttpStatus.BAD_REQUEST, ex);
        }
        boolean matches = switch (baseContentType) {
            case "image/png" -> matchesPrefix(header, VisionConstants.PNG_SIGNATURE);
            case "image/webp" -> matchesWebp(header);
            default -> matchesPrefix(header, VisionConstants.JPEG_SIGNATURE);
        };
        if (!matches) {
            throw new VisionServiceException(
                    "Uploaded file content does not match declared image type.",
                    HttpStatus.BAD_REQUEST
            );
        }
    }

    private boolean matchesPrefix(byte[] header, byte[] signature) {
        return header.length >= signature.length
                && Arrays.equals(header, 0, signature.length, signature, 0, signature.length);
    }

    private boolean matchesWebp(byte[] header) {
        return header.length >= VisionConstants.MAX_HEADER_BYTES
                && Arrays.equals(header, 0, 4, VisionConstants.WEBP_RIFF_SIGNATURE, 0, 4)
                && Arrays.equals(header, 8, 12, VisionConstants.WEBP_FORMAT_SIGNATURE, 0, 4);
    }

    /**
     * Validates extracted string lengths and numeric bounds against {@code expenses}
     * table constraints before persistence.
     *
     * @param response extracted vision response
     * @throws VisionServiceException with {@code 502 Bad Gateway} if any field violates schema bounds
     */
    private void validateExtractedResponse(VisionExpenseResponse response) {
        validateFieldLength(response.merchantName(), VisionConstants.MAX_MERCHANT_NAME_LENGTH, "merchant name");
        validateFieldLength(response.paymentMethod(), VisionConstants.MAX_PAYMENT_METHOD_LENGTH, "payment method");
        validateFieldLength(response.utrNumber(), VisionConstants.MAX_UTR_NUMBER_LENGTH, "UTR number");
        BigDecimal amount = response.amount();
        if (amount != null && (amount.signum() < 0
                || amount.setScale(2, RoundingMode.HALF_UP).compareTo(VisionConstants.MAX_AMOUNT) > 0)) {
            throw new VisionServiceException("Extracted amount is out of supported range.", HttpStatus.BAD_GATEWAY);
        }
    }

    private void validateFieldLength(String value, int maxLength, String fieldLabel) {
        if (value != null && value.length() > maxLength) {
            throw new VisionServiceException(
                    "Extracted " + fieldLabel + " exceeds maximum length.",
                    HttpStatus.BAD_GATEWAY
            );
        }
    }
}
