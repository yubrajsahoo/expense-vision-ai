package io.github.yubrajsahoo.vision.expensecoreapi.constants;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * Shared constants for {@code expense-vision-service} integration and image validation.
 *
 * @author Yubraj Sahoo
 * @since 2026-12-27
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class VisionConstants {

    public static final String EXTRACT_EXPENSE_PATH = "/api/v1/expense";
    public static final String IMAGE_PART_NAME = "image";
    public static final long MAX_FILE_SIZE_BYTES = 10L * 1024 * 1024;
    public static final Map<String, String> ALLOWED_CONTENT_TYPES = Map.of(
            "image/png", ".png",
            "image/jpeg", ".jpg",
            "image/jpg", ".jpg",
            "image/webp", ".webp"
    );
}
