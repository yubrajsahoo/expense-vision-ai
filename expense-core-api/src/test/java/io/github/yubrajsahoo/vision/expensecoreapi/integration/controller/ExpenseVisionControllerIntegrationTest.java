package io.github.yubrajsahoo.vision.expensecoreapi.integration.controller;

import io.github.yubrajsahoo.vision.expensecoreapi.annotation.IntegrationTest;
import io.github.yubrajsahoo.vision.expensecoreapi.constants.VisionConstants;
import io.github.yubrajsahoo.vision.expensecoreapi.dto.ExpenseExtractionResponse;
import io.github.yubrajsahoo.vision.expensecoreapi.helper.DataBuilder;
import io.github.yubrajsahoo.vision.expensecoreapi.repository.ExpenseRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Live end-to-end integration tests for {@code ExpenseVisionController} and
 * {@code GlobalExceptionHandler} exercising {@code POST /api/v1/expenses/extract}
 * against a running {@code expense-vision-service} and real H2 database, storing
 * HTTP JSON responses under {@code src/test/resources/output/controller}.
 *
 * <p>Requires {@code expense-vision-service} to be reachable at {@code ${vision.service.base-url}}
 * (default {@code http://localhost:8000}). Run manually with {@code ./mvnw test -Pintegration}.
 *
 * @author Yubraj Sahoo
 * @since 2026-12-27
 */
@IntegrationTest
@AutoConfigureMockMvc
class ExpenseVisionControllerIntegrationTest {

    private static final String EXTRACT_URL = "/api/v1/expenses/extract";
    private static final Path VISION_IMAGES_DIR = DataBuilder.visionImagesDir();

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ExpenseRepository expenseRepository;

    /**
     * Clears persisted expenses before each test to keep database assertions isolated.
     */
    @BeforeEach
    void setUp() {
        expenseRepository.deleteAll();
    }

    /**
     * Verifies that extracting a valid financial image returns HTTP 200, persists one row,
     * and writes the response JSON to disk.
     *
     * @throws Exception if the MockMvc request fails
     */
    @Test
    void extractExpenseValidFinancialImageReturnsOkAndSavesResponseJson() throws Exception {
        MockMultipartFile file = DataBuilder.readImageFromPath(
                VISION_IMAGES_DIR.resolve("valid_financial_image.png"),
                VisionConstants.IMAGE_PART_NAME,
                MediaType.IMAGE_PNG_VALUE
        );

        MvcResult result = mockMvc.perform(multipart(EXTRACT_URL).file(file).accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andReturn();

        String rawJson = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        ExpenseExtractionResponse response = DataBuilder.parseJson(rawJson, ExpenseExtractionResponse.class);
        Path outputFile = DataBuilder.writeOutputJson("controller/valid-financial-response.json", rawJson);

        assertThat(response.id()).isNotNull();
        assertThat(response.createdAt()).isNotNull();
        assertThat(response.updatedAt()).isNotNull();
        assertThat(response.isFinancial()).isTrue();
        assertThat(response.merchantName()).isNotBlank();
        assertThat(response.amount()).isPositive();
        assertThat(expenseRepository.count()).isEqualTo(1);
        assertThat(Files.exists(outputFile)).isTrue();
    }

    /**
     * Verifies that extracting a non-financial image returns HTTP 200 without persisting
     * a database row and writes the response JSON to disk.
     *
     * @throws Exception if the MockMvc request fails
     */
    @Test
    void extractExpenseNonFinancialImageReturnsOkAndSavesResponseJson() throws Exception {
        MockMultipartFile file = DataBuilder.readImageFromPath(
                VISION_IMAGES_DIR.resolve("invalid_financial_image.png"),
                VisionConstants.IMAGE_PART_NAME,
                MediaType.IMAGE_PNG_VALUE
        );

        MvcResult result = mockMvc.perform(multipart(EXTRACT_URL).file(file).accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andReturn();

        String rawJson = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        ExpenseExtractionResponse response = DataBuilder.parseJson(rawJson, ExpenseExtractionResponse.class);
        Path outputFile = DataBuilder.writeOutputJson("controller/invalid-financial-response.json", rawJson);

        assertThat(response.id()).isNull();
        assertThat(response.createdAt()).isNull();
        assertThat(response.updatedAt()).isNull();
        assertThat(response.isFinancial()).isFalse();
        assertThat(expenseRepository.count()).isZero();
        assertThat(Files.exists(outputFile)).isTrue();
    }

    /**
     * Verifies that omitting the {@code image} multipart part returns HTTP 400 without
     * persisting data and writes the error JSON to disk.
     *
     * @throws Exception if the MockMvc request fails
     */
    @Test
    void extractExpenseMissingImagePartReturnsBadRequestAndSavesErrorJson() throws Exception {
        MvcResult result = mockMvc.perform(multipart(EXTRACT_URL).accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Required image upload part is missing."))
                .andReturn();

        String rawJson = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        Path outputFile = DataBuilder.writeOutputJson("controller/missing-image-error.json", rawJson);

        assertThat(expenseRepository.count()).isZero();
        assertThat(Files.exists(outputFile)).isTrue();
    }

    /**
     * Verifies that uploading an unsupported content type returns HTTP 400 without
     * persisting data and writes the error JSON to disk.
     *
     * @throws Exception if the MockMvc request fails
     */
    @Test
    void extractExpenseUnsupportedContentTypeReturnsBadRequestAndSavesErrorJson() throws Exception {
        MockMultipartFile file = DataBuilder.readImage(
                "sample_receipt.gif", VisionConstants.IMAGE_PART_NAME, "image/gif");

        MvcResult result = mockMvc.perform(multipart(EXTRACT_URL).file(file).accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Unsupported image content type."))
                .andReturn();

        String rawJson = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        Path outputFile = DataBuilder.writeOutputJson("controller/unsupported-type-error.json", rawJson);

        assertThat(expenseRepository.count()).isZero();
        assertThat(Files.exists(outputFile)).isTrue();
    }

    /**
     * Verifies that uploading an empty image file returns HTTP 400 without persisting
     * data and writes the error JSON to disk.
     *
     * @throws Exception if the MockMvc request fails
     */
    @Test
    void extractExpenseEmptyImageReturnsBadRequestAndSavesErrorJson() throws Exception {
        MockMultipartFile emptyFile = DataBuilder.readImage(
                "empty.png", VisionConstants.IMAGE_PART_NAME, MediaType.IMAGE_PNG_VALUE);

        MvcResult result = mockMvc.perform(multipart(EXTRACT_URL).file(emptyFile).accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Image file must not be empty."))
                .andReturn();

        String rawJson = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        Path outputFile = DataBuilder.writeOutputJson("controller/empty-image-error.json", rawJson);

        assertThat(expenseRepository.count()).isZero();
        assertThat(Files.exists(outputFile)).isTrue();
    }

    /**
     * Verifies that requesting an unmapped path returns HTTP 404 with a sanitized
     * {@code ProblemDetail} body and writes the error JSON to disk.
     *
     * @throws Exception if the MockMvc request fails
     */
    @Test
    void missingResourceReturnsNotFoundAndSavesErrorJson() throws Exception {
        MvcResult result = mockMvc.perform(get("/non-existent-resource").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Requested resource was not found."))
                .andReturn();

        String rawJson = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        Path outputFile = DataBuilder.writeOutputJson("controller/not-found-error.json", rawJson);

        assertThat(Files.exists(outputFile)).isTrue();
    }
}
