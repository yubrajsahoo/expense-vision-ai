package io.github.yubrajsahoo.vision.expensecoreapi.constants;

import io.github.yubrajsahoo.vision.expensecoreapi.exception.VisionServiceException;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.util.unit.DataSize;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Map;

/**
 * Shared constants and lightweight helpers for {@code expense-vision-service}
 * integration, image validation, and persistence bounds.
 *
 * @author Yubraj Sahoo
 * @since 2026-12-27
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class VisionConstants {

    /** Endpoint path on {@code expense-vision-service} for receipt and UPI extraction. */
    public static final String EXTRACT_EXPENSE_PATH = "/api/v1/expense";

    /** Multipart form field name expected for uploaded image files. */
    public static final String IMAGE_PART_NAME = "image";

    /** Number of bytes per mebibyte. */
    private static final long BYTES_PER_MB = 1024L * 1024L;

    /** Default maximum permitted uploaded image file size in bytes (10 MB). */
    public static final long MAX_FILE_SIZE_BYTES = 10L * BYTES_PER_MB;

    /** Maximum length allowed for {@code merchant_name} in {@code expenses}. */
    public static final int MAX_MERCHANT_NAME_LENGTH = 255;

    /** Maximum length allowed for {@code payment_method} in {@code expenses}. */
    public static final int MAX_PAYMENT_METHOD_LENGTH = 50;

    /** Maximum length allowed for {@code utr_number} in {@code expenses}. */
    public static final int MAX_UTR_NUMBER_LENGTH = 100;

    /** Maximum monetary amount supported by {@code NUMERIC(12, 2)}. */
    public static final BigDecimal MAX_AMOUNT = new BigDecimal("9999999999.99");

    /** PNG file header magic bytes (8-byte signature). */
    public static final byte[] PNG_SIGNATURE = {
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
    };

    /** JPEG file header magic bytes (3-byte SOI/marker prefix). */
    public static final byte[] JPEG_SIGNATURE = {
            (byte) 0xFF, (byte) 0xD8, (byte) 0xFF
    };

    /** WebP RIFF container header magic bytes (offset 0–3). */
    public static final byte[] WEBP_RIFF_SIGNATURE = {0x52, 0x49, 0x46, 0x46};

    /** WebP format identifier magic bytes (offset 8–11). */
    public static final byte[] WEBP_FORMAT_SIGNATURE = {0x57, 0x45, 0x42, 0x50};

    /** Maximum number of header bytes inspected during magic-byte validation. */
    public static final int MAX_HEADER_BYTES = 12;

    /** Allowed image MIME content types mapped to their canonical file extensions. */
    public static final Map<String, String> ALLOWED_CONTENT_TYPES = Map.of(
            "image/png", ".png",
            "image/jpeg", ".jpg",
            "image/jpg", ".jpg",
            "image/webp", ".webp"
    );

    /**
     * Parses a raw {@code Content-Type} header value and returns its lowercase base MIME type
     * without parameters (for example, {@code "image/png; charset=binary"} becomes {@code "image/png"}).
     *
     * @param contentType raw MIME content type header value
     * @return lowercase base MIME type in {@code type/subtype} form
     * @throws VisionServiceException with {@code 400 Bad Request} if blank or malformed
     */
    public static String parseBaseContentType(String contentType) {
        if (contentType == null || contentType.isBlank()) {
            throw new VisionServiceException("Image content type must not be blank.", HttpStatus.BAD_REQUEST);
        }
        String trimmed = contentType.trim();
        int paramSeparator = trimmed.indexOf(';');
        String mediaEssence = (paramSeparator >= 0 ? trimmed.substring(0, paramSeparator) : trimmed).trim();
        try {
            MediaType mediaType = MediaType.parseMediaType(mediaEssence);
            return (mediaType.getType() + "/" + mediaType.getSubtype()).toLowerCase(Locale.ROOT);
        } catch (InvalidMediaTypeException ex) {
            throw new VisionServiceException("Invalid image content type.", HttpStatus.BAD_REQUEST, ex);
        }
    }

    /**
     * Formats the upload-size-exceeded error message for the configured maximum file size.
     *
     * @param maxFileSize configured maximum multipart file size
     * @return human-readable error message matching {@code maxFileSize}
     */
    public static String maxFileSizeExceededMessage(DataSize maxFileSize) {
        long bytes = maxFileSize.toBytes();
        if (bytes % BYTES_PER_MB == 0) {
            return "Image file exceeds maximum allowed size of " + (bytes / BYTES_PER_MB) + " MB.";
        }
        return "Image file exceeds maximum allowed size of " + bytes + " bytes.";
    }
}
