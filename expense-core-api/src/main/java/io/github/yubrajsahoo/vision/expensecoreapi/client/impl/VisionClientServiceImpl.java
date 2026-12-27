package io.github.yubrajsahoo.vision.expensecoreapi.client.impl;

import io.github.yubrajsahoo.vision.expensecoreapi.client.VisionClientService;
import io.github.yubrajsahoo.vision.expensecoreapi.constants.VisionConstants;
import io.github.yubrajsahoo.vision.expensecoreapi.dto.VisionErrorResponse;
import io.github.yubrajsahoo.vision.expensecoreapi.dto.VisionExpenseResponse;
import io.github.yubrajsahoo.vision.expensecoreapi.exception.VisionServiceException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.multipart.MultipartFile;

/**
 * {@link RestClient}-based implementation of {@link VisionClientService} handling only
 * outbound HTTP calls to {@code expense-vision-service}.
 *
 * @author Yubraj Sahoo
 * @since 2026-12-27
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class VisionClientServiceImpl implements VisionClientService {

    private final RestClient visionRestClient;

    /**
     * Forwards the uploaded image as a multipart form request to
     * {@code POST /api/v1/expense} on {@code expense-vision-service}.
     *
     * @param image uploaded image file to send as the {@code image} multipart part
     * @return parsed {@link VisionExpenseResponse} returned by the vision service
     * @throws VisionServiceException if the vision service returns an empty body,
     *                                an error HTTP status, or a transport failure occurs
     */
    @Override
    public VisionExpenseResponse processExpenseImage(MultipartFile image) {
        HttpHeaders partHeaders = new HttpHeaders();
        partHeaders.setContentType(MediaType.parseMediaType(image.getContentType()));

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add(VisionConstants.IMAGE_PART_NAME, new HttpEntity<Resource>(image.getResource(), partHeaders));

        try {
            VisionExpenseResponse response = visionRestClient.post()
                    .uri(VisionConstants.EXTRACT_EXPENSE_PATH)
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(VisionExpenseResponse.class);
            if (response == null) {
                throw new VisionServiceException("Empty response received from vision service.", HttpStatus.BAD_GATEWAY);
            }
            return response;
        } catch (RestClientResponseException ex) {
            log.warn("Vision service returned HTTP {}", ex.getStatusCode().value());
            throw new VisionServiceException(extractErrorMessage(ex), ex.getStatusCode(), ex);
        } catch (RestClientException ex) {
            log.warn("Vision service request failed: {}", ex.getClass().getSimpleName());
            throw new VisionServiceException(
                    "Unable to communicate with expense vision service.",
                    HttpStatus.BAD_GATEWAY,
                    ex
            );
        }
    }

    /**
     * Extracts a safe, human-readable message from a downstream error response body,
     * falling back to the HTTP status code when the body is missing, unparseable, or blank.
     *
     * @param ex HTTP error exception returned by {@link RestClient}
     * @return extracted error message or a generic status-code fallback message
     */
    private String extractErrorMessage(RestClientResponseException ex) {
        try {
            VisionErrorResponse errorBody = ex.getResponseBodyAs(VisionErrorResponse.class);
            if (errorBody != null && errorBody.message() != null && !errorBody.message().isBlank()) {
                return errorBody.message();
            }
        } catch (RuntimeException parseEx) {
            log.debug("Could not parse vision service error body: {}", parseEx.getClass().getSimpleName());
        }
        return "Vision service returned HTTP " + ex.getStatusCode().value() + ".";
    }
}
