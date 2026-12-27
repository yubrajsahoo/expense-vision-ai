package io.github.yubrajsahoo.vision.expensecoreapi.exception.handler;

import io.github.yubrajsahoo.vision.expensecoreapi.constants.VisionConstants;
import io.github.yubrajsahoo.vision.expensecoreapi.exception.VisionServiceException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.util.unit.DataSize;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Centralized REST exception handler translating standard Spring MVC, domain, and upload errors
 * into RFC 7807 {@link ProblemDetail} responses without leaking stack traces or PII.
 *
 * @author Yubraj Sahoo
 * @since 2026-12-27
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private final DataSize maxFileSize;

    /**
     * Constructs the handler using the configured multipart maximum file size.
     *
     * @param maxFileSize configured {@code spring.servlet.multipart.max-file-size} limit
     */
    public GlobalExceptionHandler(
            @Value("${spring.servlet.multipart.max-file-size:10MB}") DataSize maxFileSize
    ) {
        this.maxFileSize = maxFileSize;
    }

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
     * Translates missing multipart file upload parts into {@code 400 Bad Request}.
     *
     * @param ex Spring MVC missing multipart part exception
     * @param headers HTTP headers prepared for the response
     * @param status selected HTTP status code
     * @param request current web request
     * @return {@code 400} {@link ProblemDetail} response entity
     */
    @Override
    protected ResponseEntity<Object> handleMissingServletRequestPart(
            MissingServletRequestPartException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ProblemDetail body = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST, "Required image upload part is missing.");
        return handleExceptionInternal(ex, body, headers, status, request);
    }

    /**
     * Translates multipart upload size violations into {@code 413 Content Too Large}.
     *
     * @param ex Spring upload size exception
     * @param headers HTTP headers prepared for the response
     * @param status selected HTTP status code
     * @param request current web request
     * @return {@code 413} {@link ProblemDetail} response entity
     */
    @Override
    protected ResponseEntity<Object> handleMaxUploadSizeExceededException(
            MaxUploadSizeExceededException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ProblemDetail body = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONTENT_TOO_LARGE,
                VisionConstants.maxFileSizeExceededMessage(maxFileSize)
        );
        return handleExceptionInternal(ex, body, headers, HttpStatus.CONTENT_TOO_LARGE, request);
    }

    /**
     * Translates malformed or unreadable multipart upload requests into {@code 400 Bad Request}.
     *
     * @param ex Spring multipart parsing exception
     * @return {@code 400} {@link ProblemDetail} response without internal parser details
     */
    @ExceptionHandler(MultipartException.class)
    public ProblemDetail handleMultipartException(MultipartException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Invalid multipart upload request.");
    }

    /**
     * Translates missing static or unmapped resources into {@code 404 Not Found}.
     *
     * @param ex Spring MVC missing resource exception
     * @param headers HTTP headers prepared for the response
     * @param status selected HTTP status code
     * @param request current web request
     * @return {@code 404} {@link ProblemDetail} response entity without echoing request paths
     */
    @Override
    protected ResponseEntity<Object> handleNoResourceFoundException(
            NoResourceFoundException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ProblemDetail body = ProblemDetail.forStatusAndDetail(
                HttpStatus.NOT_FOUND, "Requested resource was not found.");
        return handleExceptionInternal(ex, body, headers, status, request);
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
