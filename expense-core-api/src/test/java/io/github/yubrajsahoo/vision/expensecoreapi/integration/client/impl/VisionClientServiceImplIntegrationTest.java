package io.github.yubrajsahoo.vision.expensecoreapi.integration.client.impl;

import io.github.yubrajsahoo.vision.expensecoreapi.annotation.IntegrationTest;
import io.github.yubrajsahoo.vision.expensecoreapi.client.VisionClientService;
import io.github.yubrajsahoo.vision.expensecoreapi.constants.VisionConstants;
import io.github.yubrajsahoo.vision.expensecoreapi.dto.VisionExpenseResponse;
import io.github.yubrajsahoo.vision.expensecoreapi.exception.VisionServiceException;
import io.github.yubrajsahoo.vision.expensecoreapi.helper.DataBuilder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Live integration tests for {@link VisionClientService} calling the real
 * {@code expense-vision-service} over HTTP and storing JSON responses under
 * {@code src/test/resources/output/client}.
 *
 * <p>Requires {@code expense-vision-service} to be reachable at {@code ${vision.service.base-url}}
 * (default {@code http://localhost:8000}). Run manually with {@code ./mvnw test -Pintegration}.
 *
 * @author Yubraj Sahoo
 * @since 2026-12-27
 */
@IntegrationTest
class VisionClientServiceImplIntegrationTest {

    private static final Path VISION_IMAGES_DIR =
            Path.of("..", "expense-vision-service", "tests", "resources", "images");

    @Autowired
    private VisionClientService visionClientService;

    /**
     * Verifies that a valid financial image returns extracted data and saves the JSON output.
     */
    @Test
    void processExpenseImageWithValidFinancialImageSavesResponseJson() {
        MockMultipartFile file = DataBuilder.readImageFromPath(
                VISION_IMAGES_DIR.resolve("valid_financial_image.png"),
                VisionConstants.IMAGE_PART_NAME,
                MediaType.IMAGE_PNG_VALUE
        );

        VisionExpenseResponse response = visionClientService.processExpenseImage(file);
        Path outputFile = DataBuilder.writeOutputJson("client/valid-financial-response.json", response);

        assertThat(response.isFinancial()).isTrue();
        assertThat(response.merchantName()).isNotBlank();
        assertThat(response.amount()).isPositive();
        assertThat(Files.exists(outputFile)).isTrue();
    }

    /**
     * Verifies that a non-financial image returns {@code isFinancial=false} and saves the JSON output.
     */
    @Test
    void processExpenseImageWithNonFinancialImageSavesResponseJson() {
        MockMultipartFile file = DataBuilder.readImageFromPath(
                VISION_IMAGES_DIR.resolve("invalid_financial_image.png"),
                VisionConstants.IMAGE_PART_NAME,
                MediaType.IMAGE_PNG_VALUE
        );

        VisionExpenseResponse response = visionClientService.processExpenseImage(file);
        Path outputFile = DataBuilder.writeOutputJson("client/invalid-financial-response.json", response);

        assertThat(response.isFinancial()).isFalse();
        assertThat(Files.exists(outputFile)).isTrue();
    }

    /**
     * Verifies that an unsupported content type throws {@link VisionServiceException} with HTTP 400
     * and writes the error payload to JSON.
     */
    @Test
    void processExpenseImageWithUnsupportedContentTypeThrowsVisionServiceException() {
        MockMultipartFile file = DataBuilder.readImage(
                "sample_receipt.gif", VisionConstants.IMAGE_PART_NAME, "image/gif");

        assertThatThrownBy(() -> visionClientService.processExpenseImage(file))
                .isInstanceOf(VisionServiceException.class)
                .satisfies(ex -> {
                    VisionServiceException visionEx = (VisionServiceException) ex;
                    Path outputFile = DataBuilder.writeOutputJson(
                            "client/unsupported-content-type-error.json",
                            Map.of(
                                    "status", visionEx.getStatusCode().value(),
                                    "message", visionEx.getMessage()
                            )
                    );
                    assertThat(visionEx.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(Files.exists(outputFile)).isTrue();
                });
    }
}
