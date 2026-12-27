package io.github.yubrajsahoo.vision.expensecoreapi.exception;

import lombok.Getter;
import org.springframework.http.HttpStatusCode;

/**
 * Exception raised when a request to {@code expense-vision-service} fails validation,
 * returns an error status, or cannot be completed.
 *
 * @author Yubraj Sahoo
 * @since 2026-12-27
 */
@Getter
public class VisionServiceException extends RuntimeException {

    /** HTTP status code associated with this failure. */
    private final HttpStatusCode statusCode;

    /**
     * Creates an exception without an underlying cause.
     *
     * @param message    safe, human-readable description of the failure
     * @param statusCode HTTP status code associated with the failure
     */
    public VisionServiceException(String message, HttpStatusCode statusCode) {
        super(message);
        this.statusCode = statusCode;
    }

    /**
     * Creates an exception wrapping an underlying transport, I/O, or client failure.
     *
     * @param message    safe, human-readable description of the failure
     * @param statusCode HTTP status code associated with the failure
     * @param cause      underlying exception
     */
    public VisionServiceException(String message, HttpStatusCode statusCode, Throwable cause) {
        super(message, cause);
        this.statusCode = statusCode;
    }
}
