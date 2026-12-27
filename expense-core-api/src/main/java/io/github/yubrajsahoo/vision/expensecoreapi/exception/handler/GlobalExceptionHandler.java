package io.github.yubrajsahoo.vision.expensecoreapi.exception.handler;

import io.github.yubrajsahoo.vision.expensecoreapi.exception.VisionServiceException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Centralized REST exception handler translating domain and upload errors into
 * RFC 7807 {@link ProblemDetail} responses without leaking stack traces or PII.
 *
 * @author Yubraj Sahoo
 * @since 2026-12-27
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * Translates {@link VisionServiceException} into a {@link ProblemDetail} preserving its HTTP status.
     *
     * @param ex domain exception raised by the vision service or client
     * @return {@link ProblemDetail} response matching the exception status and safe message
     */
    @ExceptionHandler(VisionServiceException.class)
    public ProblemDetail handleVisionServiceException(VisionServiceException ex) {
        return ProblemDetail.forStatusAndDetail(ex.getStatusCode(), ex.getMessage());
    }

    /**
     * Translates missing multipart file upload parts or parameters into {@code 400 Bad Request}.
     *
     * @param ex Spring MVC missing parameter/part exception
     * @return {@code 400} {@link ProblemDetail} response
     */
    @ExceptionHandler({MissingServletRequestPartException.class, MissingServletRequestParameterException.class})
    public ProblemDetail handleMissingUploadPart(Exception ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Required image upload part is missing.");
    }

    /**
     * Translates multipart upload size violations into {@code 413 Content Too Large}.
     *
     * @param ex Spring upload size exception
     * @return {@code 413} {@link ProblemDetail} response
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ProblemDetail handleMaxUploadSizeExceeded(MaxUploadSizeExceededException ex) {
        return ProblemDetail.forStatusAndDetail(
                HttpStatusCode.valueOf(413),
                "Image file exceeds maximum allowed size of 10 MB."
        );
    }

    /**
     * Translates missing static or unmapped resources into {@code 404 Not Found}.
     *
     * @param ex Spring MVC missing resource exception
     * @return {@code 404} {@link ProblemDetail} response without echoing request paths
     */
    @ExceptionHandler(NoResourceFoundException.class)
    public ProblemDetail handleNoResourceFound(NoResourceFoundException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Requested resource was not found.");
    }

    /**
     * Translates uncaught exceptions into a sanitized {@code 500 Internal Server Error}.
     *
     * @param ex unexpected exception
     * @return {@code 500} {@link ProblemDetail} response without stack trace details
     */
    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpectedException(Exception ex) {
        log.error("Unhandled request error: {}", ex.getClass().getSimpleName());
        return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred.");
    }
}
