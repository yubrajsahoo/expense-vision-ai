package io.github.yubrajsahoo.vision.expensecoreapi.unit.service.impl;

import io.github.yubrajsahoo.vision.expensecoreapi.annotation.UnitTest;
import io.github.yubrajsahoo.vision.expensecoreapi.client.VisionClientService;
import io.github.yubrajsahoo.vision.expensecoreapi.constants.VisionConstants;
import io.github.yubrajsahoo.vision.expensecoreapi.dto.ExpenseExtractionResponse;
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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.util.unit.DataSize;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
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

    private static final byte[] VALID_JPEG_BYTES = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0};

    @MockitoBean
    private VisionClientService visionClientService;

    @MockitoBean
    private ExpenseRepository expenseRepository;

    @Autowired
    private ExpenseVisionService expenseVisionService;

    /**
     * Verifies that a valid financial image (with mixed-case, padded content type and parameters)
     * is forwarded to the client, persisted via {@link ExpenseRepository}, and returned with its
     * generated identifier and audit timestamps.
     */
    @Test
    void processExpenseImageValidatesForwardsAndPersistsFinancialExpense() {
        MultipartFile uploaded = DataBuilder.readImage("sample_receipt.png", "file", "  IMAGE/PNG; charset=binary  ");
        VisionExpenseResponse expected = DataBuilder.readJson(
                "vision-expense-financial-padded-date.json", VisionExpenseResponse.class);
        UUID expenseId = UUID.fromString("00000000-0000-0000-0000-000000000042");
        Instant now = Instant.parse("2026-12-27T10:15:30Z");
        when(visionClientService.processExpenseImage(uploaded)).thenReturn(expected);
        when(expenseRepository.save(any(Expense.class))).thenAnswer(inv -> {
            Expense entity = inv.getArgument(0);
            entity.setId(expenseId);
            entity.setCreatedAt(now);
            entity.setUpdatedAt(now);
            return entity;
        });

        ExpenseExtractionResponse actual = expenseVisionService.processExpenseImage(uploaded);

        assertThat(actual.id()).isEqualTo(expenseId);
        assertThat(actual.isFinancial()).isTrue();
        assertThat(actual.merchantName()).isEqualTo(expected.merchantName());
        assertThat(actual.amount()).isEqualByComparingTo(expected.amount());
        assertThat(actual.date()).isEqualTo(expected.date());
        assertThat(actual.paymentMethod()).isEqualTo(expected.paymentMethod());
        assertThat(actual.utrNumber()).isEqualTo(expected.utrNumber());
        assertThat(actual.createdAt()).isEqualTo(now);
        assertThat(actual.updatedAt()).isEqualTo(now);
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
     * Verifies valid magic-byte handling for JPEG and WebP uploads.
     *
     * @param contentType declared MIME type
     */
    @ParameterizedTest
    @ValueSource(strings = {"image/jpeg", "image/jpg"})
    void processExpenseImageAcceptsValidJpegSignature(String contentType) {
        MultipartFile jpeg = new MockMultipartFile("image", "receipt.jpg", contentType, VALID_JPEG_BYTES);
        VisionExpenseResponse nonFinancial = DataBuilder.readJson(
                "vision-expense-non-financial.json", VisionExpenseResponse.class);
        when(visionClientService.processExpenseImage(jpeg)).thenReturn(nonFinancial);

        ExpenseExtractionResponse response = expenseVisionService.processExpenseImage(jpeg);

        assertThat(response.isFinancial()).isFalse();
        assertThat(response.id()).isNull();
        verify(visionClientService).processExpenseImage(jpeg);
        verifyNoInteractions(expenseRepository);
    }

    /**
     * Verifies valid magic-byte handling for WebP uploads.
     */
    @Test
    void processExpenseImageAcceptsValidWebpSignature() {
        MultipartFile webp = DataBuilder.readImage("sample_receipt.webp", "image", "image/webp");
        VisionExpenseResponse nonFinancial = DataBuilder.readJson(
                "vision-expense-non-financial.json", VisionExpenseResponse.class);
        when(visionClientService.processExpenseImage(webp)).thenReturn(nonFinancial);

        ExpenseExtractionResponse response = expenseVisionService.processExpenseImage(webp);

        assertThat(response.isFinancial()).isFalse();
        assertThat(response.id()).isNull();
        verifyNoInteractions(expenseRepository);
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

        ExpenseExtractionResponse response = expenseVisionService.processExpenseImage(maxFile);

        assertThat(response.isFinancial()).isFalse();
        assertThat(response.id()).isNull();
        assertThat(response.createdAt()).isNull();
        assertThat(response.updatedAt()).isNull();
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
        when(expenseRepository.save(any(Expense.class))).thenAnswer(inv -> inv.getArgument(0));

        expenseVisionService.processExpenseImage(uploaded);

        ArgumentCaptor<Expense> captor = ArgumentCaptor.forClass(Expense.class);
        verify(expenseRepository).save(captor.capture());
        assertThat(captor.getValue().getTransactionDate()).isNull();
    }

    /**
     * Verifies that extracted fields at exact database column and numeric limits are persisted.
     */
    @Test
    void processExpenseImageAcceptsExtractedFieldsAtExactSchemaLimits() {
        MultipartFile uploaded = DataBuilder.readImage("sample_receipt.png", "image", MediaType.IMAGE_PNG_VALUE);
        VisionExpenseResponse boundaryResponse = new VisionExpenseResponse(
                true,
                "M".repeat(VisionConstants.MAX_MERCHANT_NAME_LENGTH),
                VisionConstants.MAX_AMOUNT,
                "2026-12-27",
                "P".repeat(VisionConstants.MAX_PAYMENT_METHOD_LENGTH),
                "U".repeat(VisionConstants.MAX_UTR_NUMBER_LENGTH)
        );
        when(visionClientService.processExpenseImage(uploaded)).thenReturn(boundaryResponse);
        when(expenseRepository.save(any(Expense.class))).thenAnswer(inv -> inv.getArgument(0));

        ExpenseExtractionResponse zeroAmountResult = expenseVisionService.processExpenseImage(uploaded);
        assertThat(zeroAmountResult.amount()).isEqualByComparingTo(VisionConstants.MAX_AMOUNT);

        VisionExpenseResponse zeroResponse = new VisionExpenseResponse(
                true, null, BigDecimal.ZERO, null, null, null);
        when(visionClientService.processExpenseImage(uploaded)).thenReturn(zeroResponse);
        ExpenseExtractionResponse savedZero = expenseVisionService.processExpenseImage(uploaded);
        assertThat(savedZero.amount()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    /**
     * Verifies that overlong upstream fields are rejected with HTTP 502 before persistence.
     */
    @Test
    void processExpenseImageRejectsOverlongExtractedFields() {
        MultipartFile uploaded = DataBuilder.readImage("sample_receipt.png", "image", MediaType.IMAGE_PNG_VALUE);

        VisionExpenseResponse longMerchant = new VisionExpenseResponse(
                true, "M".repeat(VisionConstants.MAX_MERCHANT_NAME_LENGTH + 1), BigDecimal.TEN, null, null, null);
        when(visionClientService.processExpenseImage(uploaded)).thenReturn(longMerchant);
        assertThatThrownBy(() -> expenseVisionService.processExpenseImage(uploaded))
                .isInstanceOf(VisionServiceException.class)
                .hasMessageContaining("merchant name")
                .extracting(ex -> ((VisionServiceException) ex).getStatusCode())
                .isEqualTo(HttpStatus.BAD_GATEWAY);

        VisionExpenseResponse longPayment = new VisionExpenseResponse(
                true, "Store", BigDecimal.TEN, null, "P".repeat(VisionConstants.MAX_PAYMENT_METHOD_LENGTH + 1), null);
        when(visionClientService.processExpenseImage(uploaded)).thenReturn(longPayment);
        assertThatThrownBy(() -> expenseVisionService.processExpenseImage(uploaded))
                .isInstanceOf(VisionServiceException.class)
                .hasMessageContaining("payment method")
                .extracting(ex -> ((VisionServiceException) ex).getStatusCode())
                .isEqualTo(HttpStatus.BAD_GATEWAY);

        VisionExpenseResponse longUtr = new VisionExpenseResponse(
                true, "Store", BigDecimal.TEN, null, "UPI", "U".repeat(VisionConstants.MAX_UTR_NUMBER_LENGTH + 1));
        when(visionClientService.processExpenseImage(uploaded)).thenReturn(longUtr);
        assertThatThrownBy(() -> expenseVisionService.processExpenseImage(uploaded))
                .isInstanceOf(VisionServiceException.class)
                .hasMessageContaining("UTR number")
                .extracting(ex -> ((VisionServiceException) ex).getStatusCode())
                .isEqualTo(HttpStatus.BAD_GATEWAY);

        verifyNoInteractions(expenseRepository);
    }

    /**
     * Verifies that negative or out-of-range amounts are rejected with HTTP 502 before persistence.
     *
     * @param invalidAmount amount string outside {@code [0, 9999999999.99]}
     */
    @ParameterizedTest
    @ValueSource(strings = {"-0.01", "10000000000.00", "9999999999.995"})
    void processExpenseImageRejectsOutOfRangeExtractedAmount(String invalidAmount) {
        MultipartFile uploaded = DataBuilder.readImage("sample_receipt.png", "image", MediaType.IMAGE_PNG_VALUE);
        VisionExpenseResponse invalidResponse = new VisionExpenseResponse(
                true, "Store", new BigDecimal(invalidAmount), null, "UPI", null);
        when(visionClientService.processExpenseImage(uploaded)).thenReturn(invalidResponse);

        assertThatThrownBy(() -> expenseVisionService.processExpenseImage(uploaded))
                .isInstanceOf(VisionServiceException.class)
                .hasMessageContaining("amount")
                .extracting(ex -> ((VisionServiceException) ex).getStatusCode())
                .isEqualTo(HttpStatus.BAD_GATEWAY);

        verifyNoInteractions(expenseRepository);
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
     * Verifies that malformed MIME content types are rejected with HTTP 400.
     */
    @Test
    void processExpenseImageRejectsMalformedContentType() {
        MultipartFile file = DataBuilder.readImage("sample_receipt.png", "image", "not-a-valid-mime");

        assertThatThrownBy(() -> expenseVisionService.processExpenseImage(file))
                .isInstanceOf(VisionServiceException.class)
                .hasMessageContaining("Invalid image content type")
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
     * Verifies that uploads whose file signatures do not match their declared MIME type
     * (including truncated headers and mismatched WebP chunks) are rejected with HTTP 400.
     */
    @Test
    void processExpenseImageRejectsMismatchedOrTruncatedMagicBytes() {
        MultipartFile gifAsPng = DataBuilder.readImage("sample_receipt.gif", "image", MediaType.IMAGE_PNG_VALUE);
        MultipartFile shortPng = new MockMultipartFile("image", "tiny.png", MediaType.IMAGE_PNG_VALUE, new byte[]{1, 2, 3});
        MultipartFile gifAsJpeg = DataBuilder.readImage("sample_receipt.gif", "image", MediaType.IMAGE_JPEG_VALUE);
        MultipartFile shortJpeg = new MockMultipartFile("image", "tiny.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{1, 2});
        MultipartFile shortWebp = new MockMultipartFile("image", "tiny.webp", "image/webp", new byte[]{0x52, 0x49, 0x46, 0x46});
        MultipartFile badRiffWebp = new MockMultipartFile(
                "image", "bad.webp", "image/webp",
                new byte[]{0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x57, 0x45, 0x42, 0x50});
        MultipartFile badFormatWebp = new MockMultipartFile(
                "image", "bad2.webp", "image/webp",
                new byte[]{0x52, 0x49, 0x46, 0x46, 0x00, 0x00, 0x00, 0x00, 0x41, 0x56, 0x49, 0x20});

        for (MultipartFile spoofed : new MultipartFile[]{
                gifAsPng, shortPng, gifAsJpeg, shortJpeg, shortWebp, badRiffWebp, badFormatWebp
        }) {
            assertThatThrownBy(() -> expenseVisionService.processExpenseImage(spoofed))
                    .isInstanceOf(VisionServiceException.class)
                    .hasMessageContaining("does not match declared image type")
                    .extracting(ex -> ((VisionServiceException) ex).getStatusCode())
                    .isEqualTo(HttpStatus.BAD_REQUEST);
        }

        verifyNoInteractions(visionClientService, expenseRepository);
    }

    /**
     * Verifies that stream read failures during magic-byte inspection throw HTTP 400.
     */
    @Test
    void processExpenseImageMapsStreamReadFailureToBadRequest() {
        byte[] content = DataBuilder.readImageBytes("sample_receipt.png");
        MultipartFile unreadable = new MockMultipartFile("image", "broken.png", MediaType.IMAGE_PNG_VALUE, content) {
            @Override
            public InputStream getInputStream() throws IOException {
                throw new IOException("disk read error");
            }
        };

        assertThatThrownBy(() -> expenseVisionService.processExpenseImage(unreadable))
                .isInstanceOf(VisionServiceException.class)
                .hasMessageContaining("Unable to read uploaded image file")
                .extracting(ex -> ((VisionServiceException) ex).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);

        verifyNoInteractions(visionClientService, expenseRepository);
    }

    /**
     * Verifies that uploads exceeding the configured maximum file size are rejected with
     * HTTP 413 Content Too Large and a message formatted from the configured limit.
     */
    @Test
    void processExpenseImageRejectsOversizedFileWithContentTooLarge() {
        MultipartFile oversized = DataBuilder.readImageWithReportedSize(
                "sample_receipt.png", "image", MediaType.IMAGE_PNG_VALUE, VisionConstants.MAX_FILE_SIZE_BYTES + 1);

        assertThatThrownBy(() -> expenseVisionService.processExpenseImage(oversized))
                .isInstanceOf(VisionServiceException.class)
                .hasMessage("Image file exceeds maximum allowed size of 10 MB.")
                .extracting(ex -> ((VisionServiceException) ex).getStatusCode())
                .isEqualTo(HttpStatus.CONTENT_TOO_LARGE);

        assertThat(VisionConstants.maxFileSizeExceededMessage(DataSize.ofKilobytes(512)))
                .isEqualTo("Image file exceeds maximum allowed size of 524288 bytes.");

        verifyNoInteractions(visionClientService, expenseRepository);
    }
}
