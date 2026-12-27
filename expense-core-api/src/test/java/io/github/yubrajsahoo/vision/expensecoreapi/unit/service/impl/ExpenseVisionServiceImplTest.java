package io.github.yubrajsahoo.vision.expensecoreapi.unit.service.impl;

import io.github.yubrajsahoo.vision.expensecoreapi.annotation.UnitTest;
import io.github.yubrajsahoo.vision.expensecoreapi.client.VisionClientService;
import io.github.yubrajsahoo.vision.expensecoreapi.constants.VisionConstants;
import io.github.yubrajsahoo.vision.expensecoreapi.dto.VisionExpenseResponse;
import io.github.yubrajsahoo.vision.expensecoreapi.entity.Expense;
import io.github.yubrajsahoo.vision.expensecoreapi.exception.VisionServiceException;
import io.github.yubrajsahoo.vision.expensecoreapi.helper.DataBuilder;
import io.github.yubrajsahoo.vision.expensecoreapi.repository.ExpenseRepository;
import io.github.yubrajsahoo.vision.expensecoreapi.service.ExpenseVisionService;
import io.github.yubrajsahoo.vision.expensecoreapi.service.impl.ExpenseVisionServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Offline unit tests for {@link ExpenseVisionServiceImpl} using {@link MockitoBean}
 * for external client and repository boundaries only, with fixtures loaded through {@link DataBuilder}.
 *
 * @author Yubraj Sahoo
 * @since 2026-12-27
 */
@UnitTest
class ExpenseVisionServiceImplTest {

    @MockitoBean
    private VisionClientService visionClientService;

    @MockitoBean
    private ExpenseRepository expenseRepository;

    @Autowired
    private ExpenseVisionService expenseVisionService;

    /**
     * Verifies that a valid financial image (with mixed-case, padded content type)
     * is forwarded to the client and persisted via {@link ExpenseRepository}.
     */
    @Test
    void processExpenseImageValidatesForwardsAndPersistsFinancialExpense() {
        MultipartFile uploaded = DataBuilder.readImage("sample_receipt.png", "file", "  IMAGE/PNG  ");
        VisionExpenseResponse expected = DataBuilder.readJson(
                "vision-expense-financial-padded-date.json", VisionExpenseResponse.class);
        when(visionClientService.processExpenseImage(uploaded)).thenReturn(expected);

        VisionExpenseResponse actual = expenseVisionService.processExpenseImage(uploaded);

        assertThat(actual).isEqualTo(expected);
        verify(visionClientService).processExpenseImage(uploaded);

        ArgumentCaptor<Expense> captor = ArgumentCaptor.forClass(Expense.class);
        verify(expenseRepository).save(captor.capture());
        Expense saved = captor.getValue();
        assertThat(saved.getMerchantName()).isEqualTo("Sample Store");
        assertThat(saved.getAmount()).isEqualByComparingTo(new BigDecimal("250.00"));
        assertThat(saved.getTransactionDate()).isEqualTo(LocalDate.of(2026, 11, 18));
        assertThat(saved.getPaymentMethod()).isEqualTo("UPI");
        assertThat(saved.getUtrNumber()).isEqualTo("123456789012");
    }

    /**
     * Verifies that a maximum-size non-financial image is returned without interacting
     * with {@link ExpenseRepository}.
     */
    @Test
    void processExpenseImageSkipsPersistenceForNonFinancialImage() {
        MultipartFile maxFile = DataBuilder.readImageWithReportedSize(
                "sample_receipt.png", "image", MediaType.IMAGE_PNG_VALUE, VisionConstants.MAX_FILE_SIZE_BYTES);
        VisionExpenseResponse nonFinancial = DataBuilder.readJson(
                "vision-expense-non-financial.json", VisionExpenseResponse.class);
        when(visionClientService.processExpenseImage(maxFile)).thenReturn(nonFinancial);

        VisionExpenseResponse response = expenseVisionService.processExpenseImage(maxFile);

        assertThat(response.isFinancial()).isFalse();
        verify(visionClientService).processExpenseImage(maxFile);
        verifyNoInteractions(expenseRepository);
    }

    /**
     * Verifies that null, empty, blank, or malformed extracted dates are persisted as {@code null}.
     *
     * @param fixtureFile JSON fixture filename under {@code src/test/resources/json}
     */
    @ParameterizedTest
    @ValueSource(strings = {
            "vision-expense-date-null.json",
            "vision-expense-date-empty.json",
            "vision-expense-date-blank.json",
            "vision-expense-date-invalid.json"
    })
    void processExpenseImageStoresNullDateWhenExtractedDateIsBlankOrInvalid(String fixtureFile) {
        MultipartFile uploaded = DataBuilder.readImage("sample_receipt.png", "file", MediaType.IMAGE_PNG_VALUE);
        VisionExpenseResponse fixture = DataBuilder.readJson(fixtureFile, VisionExpenseResponse.class);
        when(visionClientService.processExpenseImage(uploaded)).thenReturn(fixture);

        expenseVisionService.processExpenseImage(uploaded);

        ArgumentCaptor<Expense> captor = ArgumentCaptor.forClass(Expense.class);
        verify(expenseRepository).save(captor.capture());
        assertThat(captor.getValue().getTransactionDate()).isNull();
    }

    /**
     * Verifies that null or empty uploads are rejected with HTTP 400 before calling
     * external boundaries.
     */
    @Test
    void processExpenseImageRejectsNullOrEmptyFile() {
        MultipartFile emptyFile = DataBuilder.readImage("empty.png", "image", MediaType.IMAGE_PNG_VALUE);

        assertThatThrownBy(() -> expenseVisionService.processExpenseImage(null))
                .isInstanceOf(VisionServiceException.class)
                .hasMessageContaining("must not be empty")
                .extracting(ex -> ((VisionServiceException) ex).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);

        assertThatThrownBy(() -> expenseVisionService.processExpenseImage(emptyFile))
                .isInstanceOf(VisionServiceException.class)
                .hasMessageContaining("must not be empty")
                .extracting(ex -> ((VisionServiceException) ex).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);

        verifyNoInteractions(visionClientService, expenseRepository);
    }

    /**
     * Verifies that null, empty, or whitespace-only content types are rejected with HTTP 400.
     *
     * @param contentType invalid content type header value to test
     */
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void processExpenseImageRejectsBlankContentType(String contentType) {
        MultipartFile file = DataBuilder.readImage("sample_receipt.png", "image", contentType);

        assertThatThrownBy(() -> expenseVisionService.processExpenseImage(file))
                .isInstanceOf(VisionServiceException.class)
                .hasMessageContaining("must not be blank")
                .extracting(ex -> ((VisionServiceException) ex).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);

        verifyNoInteractions(visionClientService, expenseRepository);
    }

    /**
     * Verifies that unsupported MIME content types are rejected with HTTP 400.
     *
     * @param contentType unsupported MIME content type to test
     */
    @ParameterizedTest
    @ValueSource(strings = {"application/pdf", "image/gif", "text/plain"})
    void processExpenseImageRejectsUnsupportedContentType(String contentType) {
        MultipartFile file = DataBuilder.readImage("sample_receipt.png", "image", "a.bin", contentType);

        assertThatThrownBy(() -> expenseVisionService.processExpenseImage(file))
                .isInstanceOf(VisionServiceException.class)
                .hasMessageContaining("Unsupported image content type")
                .extracting(ex -> ((VisionServiceException) ex).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);

        verifyNoInteractions(visionClientService, expenseRepository);
    }

    /**
     * Verifies that uploads exceeding {@link VisionConstants#MAX_FILE_SIZE_BYTES} are
     * rejected with HTTP 400 before calling external boundaries.
     */
    @Test
    void processExpenseImageRejectsOversizedFile() {
        MultipartFile oversized = DataBuilder.readImageWithReportedSize(
                "sample_receipt.png", "image", MediaType.IMAGE_PNG_VALUE, VisionConstants.MAX_FILE_SIZE_BYTES + 1);

        assertThatThrownBy(() -> expenseVisionService.processExpenseImage(oversized))
                .isInstanceOf(VisionServiceException.class)
                .hasMessageContaining("10 MB")
                .extracting(ex -> ((VisionServiceException) ex).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);

        verifyNoInteractions(visionClientService, expenseRepository);
    }
}
