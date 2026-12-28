package io.github.yubrajsahoo.vision.expensecoreapi.dto;

/**
 * Standardized error envelope returned by {@code expense-vision-service} on 4xx/5xx responses.
 *
 * @param error   exception or error type name reported by the vision service
 * @param message human-readable error message without sensitive details
 * @param path    request path that produced the error
 * @author Yubraj Sahoo
 * @since 2026-12-27
 */
public record VisionErrorResponse(
        String error,
        String message,
        String path
) {
}
