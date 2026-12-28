package io.github.yubrajsahoo.vision.expensecoreapi.client.impl;

import io.github.yubrajsahoo.vision.expensecoreapi.client.VisionClientService;
import io.github.yubrajsahoo.vision.expensecoreapi.constants.VisionConstants;
import io.github.yubrajsahoo.vision.expensecoreapi.dto.VisionErrorResponse;
import io.github.yubrajsahoo.vision.expensecoreapi.dto.VisionExpenseResponse;
import io.github.yubrajsahoo.vision.expensecoreapi.exception.VisionServiceException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.AbstractResource;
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

import java.io.IOException;
import java.io.InputStream;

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
     * @throws VisionServiceException if image content type is blank/malformed, the vision
     *                                service returns an empty body or error status, or a
     *                                transport failure occurs
     */
    @Override
    public VisionExpenseResponse processExpenseImage(MultipartFile image) {
        String baseContentType = VisionConstants.parseBaseContentType(image.getContentType());

        HttpHeaders partHeaders = new HttpHeaders();
        partHeaders.setContentType(MediaType.parseMediaType(baseContentType));

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add(
                VisionConstants.IMAGE_PART_NAME,
                new HttpEntity<Resource>(resolvePartResource(image, baseContentType), partHeaders)
        );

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
            int upstreamStatus = ex.getStatusCode().value();
            log.warn("Vision service returned HTTP {}", upstreamStatus);
            if (upstreamStatus == HttpStatus.BAD_REQUEST.value()) {
                throw new VisionServiceException(extractErrorMessage(ex), HttpStatus.BAD_REQUEST, ex);
            }
            throw new VisionServiceException(
                    "Vision service returned HTTP " + upstreamStatus + ".",
                    HttpStatus.BAD_GATEWAY,
                    ex
            );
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
     * Ensures the forwarded multipart resource exposes a non-blank, path-free filename
     * so FastAPI {@code UploadFile} parsing does not fail with HTTP 422.
     *
     * @param image           uploaded multipart file
     * @param baseContentType normalized lowercase MIME type
     * @return original resource when filename is already safe, otherwise a wrapped streaming resource
     */
    private Resource resolvePartResource(MultipartFile image, String baseContentType) {
        String rawFilename = image.getOriginalFilename();
        if (rawFilename != null && !rawFilename.isBlank()) {
            String normalized = rawFilename.replace('\\', '/');
            int slashIndex = normalized.lastIndexOf('/');
            String sanitized = (slashIndex >= 0 ? normalized.substring(slashIndex + 1) : normalized).trim();
            if (!sanitized.isBlank()) {
                return sanitized.equals(rawFilename)
                        ? image.getResource()
                        : new NamedMultipartResource(image, sanitized);
            }
        }
        String fallbackName = "upload" + VisionConstants.ALLOWED_CONTENT_TYPES.getOrDefault(baseContentType, ".bin");
        return new NamedMultipartResource(image, fallbackName);
    }

    /**
     * Extracts a safe, human-readable message from a downstream {@code 400 Bad Request}
     * response body, falling back to the HTTP status code when missing, unparseable, or blank.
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

    /**
     * Streaming {@link Resource} wrapper overriding only the multipart part filename.
     */
    private static final class NamedMultipartResource extends AbstractResource {

        private final MultipartFile delegate;
        private final String filename;

        private NamedMultipartResource(MultipartFile delegate, String filename) {
            this.delegate = delegate;
            this.filename = filename;
        }

        @Override
        public String getFilename() {
            return filename;
        }

        @Override
        public long contentLength() {
            return delegate.getSize();
        }

        @Override
        public InputStream getInputStream() throws IOException {
            return delegate.getInputStream();
        }

        @Override
        public String getDescription() {
            return "NamedMultipartResource[" + filename + "]";
        }
    }
}
