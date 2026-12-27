package io.github.yubrajsahoo.vision.expensecoreapi.client;

import io.github.yubrajsahoo.vision.expensecoreapi.dto.VisionExpenseResponse;
import io.github.yubrajsahoo.vision.expensecoreapi.exception.VisionServiceException;
import org.springframework.web.multipart.MultipartFile;

/**
 * Outbound REST client contract for calling {@code expense-vision-service}.
 *
 * @author Yubraj Sahoo
 * @since 2026-12-27
 */
public interface VisionClientService {

    /**
     * Calls {@code POST /api/v1/expense} on {@code expense-vision-service} with the
     * provided image file and returns the extracted expense response.
     *
     * @param image uploaded image file to forward as the {@code image} multipart part
     * @return structured expense extraction response from {@code expense-vision-service}
     * @throws VisionServiceException if the vision service returns an error status, an empty body,
     *                                or cannot be reached
     */
    VisionExpenseResponse processExpenseImage(MultipartFile image);
}
