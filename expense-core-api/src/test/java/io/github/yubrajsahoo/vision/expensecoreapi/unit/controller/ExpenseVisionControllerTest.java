package io.github.yubrajsahoo.vision.expensecoreapi.unit.controller;

import io.github.yubrajsahoo.vision.expensecoreapi.annotation.UnitTest;
import io.github.yubrajsahoo.vision.expensecoreapi.constants.VisionConstants;
import io.github.yubrajsahoo.vision.expensecoreapi.controller.ExpenseVisionController;
import io.github.yubrajsahoo.vision.expensecoreapi.dto.VisionExpenseResponse;
import io.github.yubrajsahoo.vision.expensecoreapi.exception.VisionServiceException;
import io.github.yubrajsahoo.vision.expensecoreapi.helper.DataBuilder;
import io.github.yubrajsahoo.vision.expensecoreapi.service.ExpenseVisionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Offline WebMVC slice tests for {@link ExpenseVisionController} and
 * {@code GlobalExceptionHandler} using fixtures loaded through {@link DataBuilder}.
 *
 * @author Yubraj Sahoo
 * @since 2026-12-27
 */
@UnitTest
@AutoConfigureMockMvc
class ExpenseVisionControllerTest {

    private static final String EXTRACT_URL = "/api/v1/expenses/extract";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ExpenseVisionService expenseVisionService;

    /**
     * Verifies that a valid upload returns HTTP 200 with the expected snake_case JSON fields.
     *
     * @throws Exception if the MockMvc request fails
     */
    @Test
    void extractExpenseReturnsOkWithStructuredResponse() throws Exception {
        MockMultipartFile file = DataBuilder.readImage(
                "sample_receipt.png", VisionConstants.IMAGE_PART_NAME, MediaType.IMAGE_PNG_VALUE);
        VisionExpenseResponse fixture = DataBuilder.readJson(
                "vision-expense-financial.json", VisionExpenseResponse.class);
        when(expenseVisionService.processExpenseImage(any())).thenReturn(fixture);

        mockMvc.perform(multipart(EXTRACT_URL).file(file).accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.is_financial").value(true))
                .andExpect(jsonPath("$.merchant_name").value("Sample Supermarket"))
                .andExpect(jsonPath("$.amount").value(1450.00))
                .andExpect(jsonPath("$.date").value("2026-11-18"))
                .andExpect(jsonPath("$.payment_method").value("UPI"))
                .andExpect(jsonPath("$.utr_number").value("123456789012"));

        verify(expenseVisionService).processExpenseImage(any());
    }

    /**
     * Verifies that omitting the required {@code image} multipart part returns HTTP 400
     * without invoking the service.
     *
     * @throws Exception if the MockMvc request fails
     */
    @Test
    void extractExpenseReturnsBadRequestWhenImagePartIsMissing() throws Exception {
        mockMvc.perform(multipart(EXTRACT_URL).accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Required image upload part is missing."));

        verifyNoInteractions(expenseVisionService);
    }

    /**
     * Verifies that {@link VisionServiceException} is translated into a {@code ProblemDetail}
     * preserving the exception status code and message.
     *
     * @throws Exception if the MockMvc request fails
     */
    @Test
    void extractExpenseMapsVisionServiceExceptionToProblemDetail() throws Exception {
        MockMultipartFile file = DataBuilder.readImage(
                "sample_receipt.gif", VisionConstants.IMAGE_PART_NAME, "image/gif");
        when(expenseVisionService.processExpenseImage(any()))
                .thenThrow(new VisionServiceException("Unsupported image content type.", HttpStatus.BAD_REQUEST));

        mockMvc.perform(multipart(EXTRACT_URL).file(file).accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Unsupported image content type."));
    }

    /**
     * Verifies that {@link MaxUploadSizeExceededException} is mapped to HTTP 413
     * Content Too Large.
     *
     * @throws Exception if the MockMvc request fails
     */
    @Test
    void extractExpenseMapsMaxUploadSizeExceededToContentTooLarge() throws Exception {
        MockMultipartFile file = DataBuilder.readImage(
                "sample_receipt.png", VisionConstants.IMAGE_PART_NAME, MediaType.IMAGE_PNG_VALUE);
        when(expenseVisionService.processExpenseImage(any()))
                .thenThrow(new MaxUploadSizeExceededException(VisionConstants.MAX_FILE_SIZE_BYTES));

        mockMvc.perform(multipart(EXTRACT_URL).file(file).accept(MediaType.APPLICATION_JSON))
                .andExpect(status().is(413))
                .andExpect(jsonPath("$.detail").value("Image file exceeds maximum allowed size of 10 MB."));
    }

    /**
     * Verifies that unmapped routes return HTTP 404 with a sanitized {@code ProblemDetail} message.
     *
     * @throws Exception if the MockMvc request fails
     */
    @Test
    void missingResourceMapsNoResourceFoundExceptionToNotFound() throws Exception {
        mockMvc.perform(get("/non-existent-resource").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Requested resource was not found."));
    }

    /**
     * Verifies that unexpected runtime exceptions return a sanitized HTTP 500 response
     * without leaking internal error messages.
     *
     * @throws Exception if the MockMvc request fails
     */
    @Test
    void extractExpenseMapsUnexpectedExceptionToSanitizedInternalServerError() throws Exception {
        MockMultipartFile file = DataBuilder.readImage(
                "sample_receipt.png", VisionConstants.IMAGE_PART_NAME, MediaType.IMAGE_PNG_VALUE);
        when(expenseVisionService.processExpenseImage(any()))
                .thenThrow(new RuntimeException("sensitive internal detail"));

        mockMvc.perform(multipart(EXTRACT_URL).file(file).accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.detail").value("An unexpected error occurred."));
    }
}
