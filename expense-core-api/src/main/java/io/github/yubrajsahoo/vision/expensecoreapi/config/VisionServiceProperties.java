package io.github.yubrajsahoo.vision.expensecoreapi.config;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * Configuration properties for connecting to the {@code expense-vision-service} REST API.
 *
 * @param baseUrl        base URL of the vision service (e.g., {@code http://localhost:8000})
 * @param connectTimeout positive TCP connection timeout for outbound requests
 * @param readTimeout    positive socket read timeout for outbound requests
 * @author Yubraj Sahoo
 * @since 2026-12-27
 */
@Validated
@ConfigurationProperties(prefix = "vision.service")
public record VisionServiceProperties(
        @NotBlank String baseUrl,
        @NotNull @DefaultValue("5s") Duration connectTimeout,
        @NotNull @DefaultValue("30s") Duration readTimeout
) {

    /**
     * Ensures {@code connectTimeout} is strictly positive when non-null.
     *
     * @return {@code true} when {@code connectTimeout} is null (validated by {@link NotNull}) or positive
     */
    @AssertTrue(message = "connectTimeout must be greater than zero")
    public boolean isConnectTimeoutPositive() {
        return connectTimeout == null || connectTimeout.compareTo(Duration.ZERO) > 0;
    }

    /**
     * Ensures {@code readTimeout} is strictly positive when non-null.
     *
     * @return {@code true} when {@code readTimeout} is null (validated by {@link NotNull}) or positive
     */
    @AssertTrue(message = "readTimeout must be greater than zero")
    public boolean isReadTimeoutPositive() {
        return readTimeout == null || readTimeout.compareTo(Duration.ZERO) > 0;
    }
}
