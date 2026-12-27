package io.github.yubrajsahoo.vision.expensecoreapi.config;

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
 * @param connectTimeout TCP connection timeout for outbound requests
 * @param readTimeout    socket read timeout for outbound requests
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
}
