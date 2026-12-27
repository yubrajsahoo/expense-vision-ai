package io.github.yubrajsahoo.vision.expensecoreapi.unit.client.impl;

import io.github.yubrajsahoo.vision.expensecoreapi.annotation.UnitTest;
import io.github.yubrajsahoo.vision.expensecoreapi.client.VisionClientService;
import io.github.yubrajsahoo.vision.expensecoreapi.client.impl.VisionClientServiceImpl;
import io.github.yubrajsahoo.vision.expensecoreapi.dto.VisionExpenseResponse;
import io.github.yubrajsahoo.vision.expensecoreapi.exception.VisionServiceException;
import io.github.yubrajsahoo.vision.expensecoreapi.helper.DataBuilder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/**
 * Offline unit tests for {@link VisionClientServiceImpl} using {@link MockRestServiceServer}
 * and fixtures loaded through {@link DataBuilder}.
 *
 * @author Yubraj Sahoo
 * @since 2026-12-27
 */
@UnitTest
class VisionClientServiceImplTest {

    private static final String BASE_URL = "http://localhost:8000";

    private MockRestServiceServer server;
    private VisionClientService visionClientService;

    /**
     * Initializes a {@link RestClient} bound to {@link MockRestServiceServer} before each test.
     */
    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE_URL);
        server = MockRestServiceServer.bindTo(builder).build();
        visionClientService = new VisionClientServiceImpl(builder.build());
    }

    /**
     * Verifies multipart POST formatting, headers, payload bytes, and JSON deserialization
     * for a financial expense response.
     */
    @Test
    void processExpenseImagePostsMultipartFileAndReturnsParsedResponse() {
        MultipartFile file = DataBuilder.readImage("sample_receipt.png", "image", MediaType.IMAGE_PNG_VALUE);
        String expectedPayload = new String(DataBuilder.readImageBytes("sample_receipt.png"), StandardCharsets.ISO_8859_1);

        server.expect(requestTo(BASE_URL + "/api/v1/expense"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE))
                .andExpect(request -> {
                    MockClientHttpRequest mockRequest = (MockClientHttpRequest) request;
                    String contentType = mockRequest.getHeaders().getFirst(HttpHeaders.CONTENT_TYPE);
                    assertThat(contentType).startsWith(MediaType.MULTIPART_FORM_DATA_VALUE);
                    assertThat(new String(mockRequest.getBodyAsBytes(), StandardCharsets.ISO_8859_1))
                            .contains("name=\"image\"; filename=\"sample_receipt.png\"")
                            .contains("Content-Type: image/png")
                            .contains(expectedPayload);
                })
                .andRespond(withSuccess(
                        DataBuilder.readJson("vision-expense-financial.json"),
                        MediaType.APPLICATION_JSON
                ));

        VisionExpenseResponse response = visionClientService.processExpenseImage(file);

        assertThat(response.isFinancial()).isTrue();
        assertThat(response.merchantName()).isEqualTo("Sample Supermarket");
        assertThat(response.amount()).isEqualByComparingTo(new BigDecimal("1450.00"));
        assertThat(response.date()).isEqualTo("2026-11-18");
        assertThat(response.paymentMethod()).isEqualTo("UPI");
        assertThat(response.utrNumber()).isEqualTo("123456789012");
        server.verify();
    }

    /**
     * Verifies that the explicit part {@code Content-Type} is preserved even when the
     * uploaded filename has no extension.
     */
    @Test
    void processExpenseImagePreservesExplicitContentTypeWithoutExtension() {
        MultipartFile file = DataBuilder.readImage("sample_receipt.webp", "image", "receipt_no_ext", "image/webp");

        server.expect(requestTo(BASE_URL + "/api/v1/expense"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(request -> assertThat(((MockClientHttpRequest) request).getBodyAsString())
                        .contains("name=\"image\"; filename=\"receipt_no_ext\"")
                        .contains("Content-Type: image/webp"))
                .andRespond(withSuccess(
                        DataBuilder.readJson("vision-expense-non-financial.json"),
                        MediaType.APPLICATION_JSON
                ));

        VisionExpenseResponse response = visionClientService.processExpenseImage(file);

        assertThat(response.isFinancial()).isFalse();
        server.verify();
    }

    /**
     * Verifies that an empty 2xx response body throws {@link VisionServiceException}
     * with HTTP 502 Bad Gateway.
     */
    @Test
    void processExpenseImageThrowsOnEmptyResponseBody() {
        MultipartFile file = DataBuilder.readImage("sample_receipt.png", "image", MediaType.IMAGE_PNG_VALUE);

        server.expect(requestTo(BASE_URL + "/api/v1/expense"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess());

        assertThatThrownBy(() -> visionClientService.processExpenseImage(file))
                .isInstanceOf(VisionServiceException.class)
                .hasMessageContaining("Empty response")
                .extracting(ex -> ((VisionServiceException) ex).getStatusCode())
                .isEqualTo(HttpStatus.BAD_GATEWAY);
        server.verify();
    }

    /**
     * Verifies that a structured JSON error body is mapped to {@link VisionServiceException}
     * preserving its status code and message.
     */
    @Test
    void processExpenseImageMapsStructuredErrorResponse() {
        MultipartFile file = DataBuilder.readImage("sample_receipt.gif", "image", "image/gif");

        server.expect(requestTo(BASE_URL + "/api/v1/expense"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(DataBuilder.readJson("vision-error-invalid-image.json")));

        assertThatThrownBy(() -> visionClientService.processExpenseImage(file))
                .isInstanceOf(VisionServiceException.class)
                .hasMessage("Unsupported file type.")
                .extracting(ex -> ((VisionServiceException) ex).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
        server.verify();
    }

    /**
     * Verifies fallback status messaging when the JSON error body has a blank or null message.
     *
     * @param errorFixture fixture filename under {@code src/test/resources/json}
     */
    @ParameterizedTest
    @ValueSource(strings = {
            "vision-error-blank-message.json",
            "vision-error-null-message.json"
    })
    void processExpenseImageUsesFallbackMessageWhenErrorMessageMissing(String errorFixture) {
        MultipartFile file = DataBuilder.readImage("sample_receipt.png", "image", MediaType.IMAGE_PNG_VALUE);

        server.expect(requestTo(BASE_URL + "/api/v1/expense"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.BAD_GATEWAY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(DataBuilder.readJson(errorFixture)));

        assertThatThrownBy(() -> visionClientService.processExpenseImage(file))
                .isInstanceOf(VisionServiceException.class)
                .hasMessage("Vision service returned HTTP 502.")
                .extracting(ex -> ((VisionServiceException) ex).getStatusCode())
                .isEqualTo(HttpStatus.BAD_GATEWAY);
        server.verify();
    }

    /**
     * Verifies fallback status messaging when an error response has an empty body.
     */
    @Test
    void processExpenseImageUsesFallbackMessageWhenErrorBodyIsEmpty() {
        MultipartFile file = DataBuilder.readImage("sample_receipt.png", "image", MediaType.IMAGE_PNG_VALUE);

        server.expect(requestTo(BASE_URL + "/api/v1/expense"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.BAD_GATEWAY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(""));

        assertThatThrownBy(() -> visionClientService.processExpenseImage(file))
                .isInstanceOf(VisionServiceException.class)
                .hasMessage("Vision service returned HTTP 502.")
                .extracting(ex -> ((VisionServiceException) ex).getStatusCode())
                .isEqualTo(HttpStatus.BAD_GATEWAY);
        server.verify();
    }

    /**
     * Verifies fallback status messaging when an error response body is non-JSON plain text.
     */
    @Test
    void processExpenseImageUsesFallbackMessageWhenErrorBodyIsNotJson() {
        MultipartFile file = DataBuilder.readImage("sample_receipt.png", "image", MediaType.IMAGE_PNG_VALUE);

        server.expect(requestTo(BASE_URL + "/api/v1/expense"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.BAD_GATEWAY)
                        .contentType(MediaType.TEXT_PLAIN)
                        .body("Bad Gateway"));

        assertThatThrownBy(() -> visionClientService.processExpenseImage(file))
                .isInstanceOf(VisionServiceException.class)
                .hasMessage("Vision service returned HTTP 502.")
                .extracting(ex -> ((VisionServiceException) ex).getStatusCode())
                .isEqualTo(HttpStatus.BAD_GATEWAY);
        server.verify();
    }

    /**
     * Verifies that transport failures such as {@link ResourceAccessException} are wrapped
     * in {@link VisionServiceException} with HTTP 502 Bad Gateway.
     */
    @Test
    void processExpenseImageWrapsTransportFailureAsBadGateway() {
        MultipartFile file = DataBuilder.readImage("sample_receipt.png", "image", MediaType.IMAGE_PNG_VALUE);

        server.expect(requestTo(BASE_URL + "/api/v1/expense"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(request -> {
                    throw new ResourceAccessException("Connection refused");
                });

        assertThatThrownBy(() -> visionClientService.processExpenseImage(file))
                .isInstanceOf(VisionServiceException.class)
                .hasMessageContaining("Unable to communicate")
                .hasCauseInstanceOf(ResourceAccessException.class)
                .extracting(ex -> ((VisionServiceException) ex).getStatusCode())
                .isEqualTo(HttpStatus.BAD_GATEWAY);
        server.verify();
    }
}
