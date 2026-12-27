package io.github.yubrajsahoo.vision.expensecoreapi.integration.service.impl;

import io.github.yubrajsahoo.vision.expensecoreapi.annotation.IntegrationTest;
import io.github.yubrajsahoo.vision.expensecoreapi.constants.VisionConstants;
import io.github.yubrajsahoo.vision.expensecoreapi.dto.ExpenseExtractionResponse;
import io.github.yubrajsahoo.vision.expensecoreapi.entity.Expense;
import io.github.yubrajsahoo.vision.expensecoreapi.exception.VisionServiceException;
import io.github.yubrajsahoo.vision.expensecoreapi.helper.DataBuilder;
import io.github.yubrajsahoo.vision.expensecoreapi.repository.ExpenseRepository;
import io.github.yubrajsahoo.vision.expensecoreapi.service.ExpenseVisionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Live integration tests for {@link ExpenseVisionService} exercising real validation,
 * {@code expense-vision-service} HTTP extraction, MapStruct mapping, and H2 persistence,
 * storing JSON outputs under {@code src/test/resources/output/service}.
 *
 * <p>Requires {@code expense-vision-service} to be reachable at {@code ${vision.service.base-url}}
 * (default {@code http://localhost:8000}). Run manually with {@code ./mvnw test -Pintegration}.
 *
 * @author Yubraj Sahoo
 * @since 2026-12-27
 */
@IntegrationTest
class ExpenseVisionServiceImplIntegrationTest {

    private static final Path VISION_IMAGES_DIR = DataBuilder.visionImagesDir();

    @Autowired
    private ExpenseVisionService expenseVisionService;

    @Autowired
    private ExpenseRepository expenseRepository;

    /**
     * Clears persisted expenses before each test to keep service assertions isolated.
     */
    @BeforeEach
    void setUp() {
        expenseRepository.deleteAll();
    }

    /**
     * Verifies the full flow of validation, live extraction, mapping, and persistence
     * for a valid financial image.
     */
    @Test
    void processExpenseImageValidatesCallsVisionAndPersistsFinancialExpense() {
        MockMultipartFile file = DataBuilder.readImageFromPath(
                VISION_IMAGES_DIR.resolve("valid_financial_image.png"),
                VisionConstants.IMAGE_PART_NAME,
                MediaType.IMAGE_PNG_VALUE
        );

        ExpenseExtractionResponse response = expenseVisionService.processExpenseImage(file);
        List<Expense> persisted = expenseRepository.findAll();

        Path responseFile = DataBuilder.writeOutputJson("service/valid-financial-response.json", response);
        Path entityFile = DataBuilder.writeOutputJson("service/persisted-expense.json", persisted.getFirst());

        assertThat(response.isFinancial()).isTrue();
        assertThat(persisted).hasSize(1);
        Expense saved = persisted.getFirst();
        assertThat(saved.getId()).isNotNull();
        assertThat(response.id()).isEqualTo(saved.getId());
        assertThat(response.createdAt()).isEqualTo(saved.getCreatedAt());
        assertThat(response.updatedAt()).isEqualTo(saved.getUpdatedAt());
        assertThat(saved.getMerchantName()).isEqualTo(response.merchantName());
        assertThat(saved.getAmount()).isEqualByComparingTo(response.amount());
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isNotNull();
        assertThat(Files.exists(responseFile)).isTrue();
        assertThat(Files.exists(entityFile)).isTrue();
    }

    /**
     * Verifies that a non-financial image is returned without persisting an {@link Expense}.
     */
    @Test
    void processExpenseImageSkipsPersistenceForNonFinancialImage() {
        MockMultipartFile file = DataBuilder.readImageFromPath(
                VISION_IMAGES_DIR.resolve("invalid_financial_image.png"),
                VisionConstants.IMAGE_PART_NAME,
                MediaType.IMAGE_PNG_VALUE
        );

        ExpenseExtractionResponse response = expenseVisionService.processExpenseImage(file);
        Path outputFile = DataBuilder.writeOutputJson("service/invalid-financial-response.json", response);

        assertThat(response.isFinancial()).isFalse();
        assertThat(response.id()).isNull();
        assertThat(expenseRepository.count()).isZero();
        assertThat(Files.exists(outputFile)).isTrue();
    }

    /**
     * Verifies that an empty image upload fails validation with HTTP 400 and persists nothing.
     */
    @Test
    void processExpenseImageRejectsEmptyFileWithoutCallingVisionOrPersisting() {
        MultipartFile emptyFile = DataBuilder.readImage("empty.png", VisionConstants.IMAGE_PART_NAME, MediaType.IMAGE_PNG_VALUE);

        assertThatThrownBy(() -> expenseVisionService.processExpenseImage(emptyFile))
                .isInstanceOf(VisionServiceException.class)
                .hasMessageContaining("must not be empty")
                .extracting(ex -> ((VisionServiceException) ex).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);

        assertThat(expenseRepository.count()).isZero();
    }

    /**
     * Verifies that null, empty, or whitespace-only content types fail with HTTP 400.
     *
     * @param contentType invalid content type header value to test
     */
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void processExpenseImageRejectsBlankContentType(String contentType) {
        MultipartFile file = DataBuilder.readImage("sample_receipt.png", VisionConstants.IMAGE_PART_NAME, contentType);

        assertThatThrownBy(() -> expenseVisionService.processExpenseImage(file))
                .isInstanceOf(VisionServiceException.class)
                .hasMessageContaining("must not be blank")
                .extracting(ex -> ((VisionServiceException) ex).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);

        assertThat(expenseRepository.count()).isZero();
    }

    /**
     * Verifies that disallowed MIME content types fail validation with HTTP 400.
     *
     * @param contentType unsupported MIME content type to test
     */
    @ParameterizedTest
    @ValueSource(strings = {"application/pdf", "image/gif", "text/plain"})
    void processExpenseImageRejectsUnsupportedContentType(String contentType) {
        MultipartFile file = DataBuilder.readImage("sample_receipt.png", VisionConstants.IMAGE_PART_NAME, "a.bin", contentType);

        assertThatThrownBy(() -> expenseVisionService.processExpenseImage(file))
                .isInstanceOf(VisionServiceException.class)
                .hasMessageContaining("Unsupported image content type")
                .extracting(ex -> ((VisionServiceException) ex).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);

        assertThat(expenseRepository.count()).isZero();
    }
}
