package io.github.yubrajsahoo.vision.expensecoreapi.helper;

import lombok.experimental.UtilityClass;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mock.web.MockMultipartFile;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Shared test data loader fetching synthetic JSON and image fixtures from
 * {@code src/test/resources/json} and {@code src/test/resources/image}, reading
 * integration images from disk paths, and writing live integration outputs to
 * {@code src/test/resources/output}.
 *
 * @author Yubraj Sahoo
 * @since 2026-12-27
 */
@UtilityClass
public class DataBuilder {

    private static final String JSON_DIR = "json/";
    private static final String IMAGE_DIR = "image/";
    private static final Path PROJECT_ROOT = resolveProjectRoot();
    private static final Path OUTPUT_DIR = PROJECT_ROOT.resolve(Path.of("src", "test", "resources", "output"));
    private static final Path VISION_IMAGES_DIR = PROJECT_ROOT.getParent()
            .resolve(Path.of("expense-vision-service", "tests", "resources", "images"))
            .normalize();
    private static final ObjectMapper OBJECT_MAPPER = JsonMapper.builder().build();

    /**
     * Resolves the {@code expense-core-api} module root directory from the test classpath
     * location rather than the JVM working directory.
     *
     * @return absolute normalized path to {@code expense-core-api}
     */
    private static Path resolveProjectRoot() {
        try {
            Path current = Path.of(DataBuilder.class.getProtectionDomain().getCodeSource().getLocation().toURI())
                    .toAbsolutePath()
                    .normalize();
            while (current != null && !Files.exists(current.resolve("pom.xml"))) {
                current = current.getParent();
            }
            if (current != null) {
                return current;
            }
        } catch (URISyntaxException ex) {
            throw new IllegalStateException("Failed to resolve expense-core-api project root.", ex);
        }
        throw new IllegalStateException("Could not locate pom.xml above test classpath.");
    }

    /**
     * Returns the absolute path to {@code expense-vision-service/tests/resources/images},
     * independent of the JVM working directory.
     *
     * @return normalized path to the shared integration test image directory
     */
    public static Path visionImagesDir() {
        return VISION_IMAGES_DIR;
    }

    /**
     * Reads a JSON fixture file as raw UTF-8 text from {@code src/test/resources/json}.
     *
     * @param fileName fixture file name relative to {@code json/}
     * @return raw UTF-8 JSON content
     * @throws UncheckedIOException if the fixture cannot be read
     */
    public static String readJson(String fileName) {
        String path = JSON_DIR + fileName;
        ClassPathResource resource = new ClassPathResource(path);
        try {
            return resource.getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new UncheckedIOException("Failed to read JSON test fixture: " + path, ex);
        }
    }

    /**
     * Reads and deserializes a JSON fixture from {@code src/test/resources/json} into {@code targetType}.
     *
     * @param fileName   fixture file name relative to {@code json/}
     * @param targetType target class or record type to deserialize into
     * @param <T>        deserialized type parameter
     * @return deserialized fixture instance
     * @throws UncheckedIOException if the fixture cannot be read
     */
    public static <T> T readJson(String fileName, Class<T> targetType) {
        return OBJECT_MAPPER.readValue(readJson(fileName), targetType);
    }

    /**
     * Reads an image fixture as raw bytes from {@code src/test/resources/image}.
     *
     * @param fileName fixture file name relative to {@code image/}
     * @return raw fixture bytes
     * @throws UncheckedIOException if the fixture cannot be read
     */
    public static byte[] readImageBytes(String fileName) {
        String path = IMAGE_DIR + fileName;
        ClassPathResource resource = new ClassPathResource(path);
        try {
            return resource.getContentAsByteArray();
        } catch (IOException ex) {
            throw new UncheckedIOException("Failed to read image test fixture: " + path, ex);
        }
    }

    /**
     * Builds a {@link MockMultipartFile} from an image fixture using its file name as the original file name.
     *
     * @param fileName    fixture file name relative to {@code image/}
     * @param partName    multipart form part name
     * @param contentType MIME content type header value (may be {@code null} or blank for negative tests)
     * @return populated {@link MockMultipartFile}
     */
    public static MockMultipartFile readImage(String fileName, String partName, String contentType) {
        return readImage(fileName, partName, fileName, contentType);
    }

    /**
     * Builds a {@link MockMultipartFile} from an image fixture with a custom original file name.
     *
     * @param fileName         fixture file name relative to {@code image/}
     * @param partName         multipart form part name
     * @param originalFilename original file name reported by the multipart upload
     * @param contentType      MIME content type header value (may be {@code null} or blank for negative tests)
     * @return populated {@link MockMultipartFile}
     */
    public static MockMultipartFile readImage(
            String fileName,
            String partName,
            String originalFilename,
            String contentType
    ) {
        return new MockMultipartFile(partName, originalFilename, contentType, readImageBytes(fileName));
    }

    /**
     * Builds a {@link MockMultipartFile} backed by an image fixture while overriding {@link MockMultipartFile#getSize()}
     * to test file-size boundary validation without storing large binary files in the repository.
     *
     * @param fileName     fixture file name relative to {@code image/}
     * @param partName     multipart form part name
     * @param contentType  MIME content type header value
     * @param reportedSize synthetic size in bytes returned by {@code getSize()}
     * @return populated {@link MockMultipartFile} reporting {@code reportedSize}
     */
    public static MockMultipartFile readImageWithReportedSize(
            String fileName,
            String partName,
            String contentType,
            long reportedSize
    ) {
        byte[] content = readImageBytes(fileName);
        return new MockMultipartFile(partName, fileName, contentType, content) {
            @Override
            public long getSize() {
                return reportedSize;
            }
        };
    }

    /**
     * Reads an image directly from a filesystem path into a {@link MockMultipartFile}
     * for live integration tests.
     *
     * @param imagePath   filesystem path to the image file
     * @param partName    multipart form part name
     * @param contentType MIME content type header value
     * @return populated {@link MockMultipartFile}
     * @throws UncheckedIOException if the image file cannot be read
     */
    public static MockMultipartFile readImageFromPath(Path imagePath, String partName, String contentType) {
        try {
            byte[] content = Files.readAllBytes(imagePath);
            String fileName = imagePath.getFileName().toString();
            return new MockMultipartFile(partName, fileName, contentType, content);
        } catch (IOException ex) {
            throw new UncheckedIOException("Failed to read image file: " + imagePath, ex);
        }
    }

    /**
     * Parses a JSON string using Jackson and returns the deserialized instance.
     *
     * @param json       raw UTF-8 JSON content
     * @param targetType target class or record type to deserialize into
     * @param <T>        deserialized type parameter
     * @return deserialized instance
     */
    public static <T> T parseJson(String json, Class<T> targetType) {
        return OBJECT_MAPPER.readValue(json, targetType);
    }

    /**
     * Writes pretty-printed UTF-8 JSON output under {@code src/test/resources/output},
     * creating any nested subdirectories referenced by {@code fileName}.
     *
     * @param fileName    output file path relative to {@code src/test/resources/output}
     * @param jsonContent raw JSON response payload to format and store
     * @return resolved path of the written output file
     * @throws UncheckedIOException if the output directory or file cannot be written
     */
    public static Path writeOutputJson(String fileName, String jsonContent) {
        Path outputPath = OUTPUT_DIR.resolve(fileName);
        try {
            Files.createDirectories(outputPath.getParent());
            Object parsed = OBJECT_MAPPER.readValue(jsonContent, Object.class);
            String prettyJson = OBJECT_MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(parsed);
            Files.writeString(outputPath, prettyJson + System.lineSeparator(), StandardCharsets.UTF_8);
            return outputPath;
        } catch (IOException ex) {
            throw new UncheckedIOException("Failed to write JSON test output: " + outputPath, ex);
        }
    }

    /**
     * Serializes an object (DTO, entity, or map) as pretty-printed UTF-8 JSON under
     * {@code src/test/resources/output}, creating any nested subdirectories referenced by {@code fileName}.
     *
     * @param fileName output file path relative to {@code src/test/resources/output}
     * @param payload  object to serialize to JSON
     * @return resolved path of the written output file
     * @throws UncheckedIOException if the output directory or file cannot be written
     */
    public static Path writeOutputJson(String fileName, Object payload) {
        Path outputPath = OUTPUT_DIR.resolve(fileName);
        try {
            Files.createDirectories(outputPath.getParent());
            String prettyJson = OBJECT_MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(payload);
            Files.writeString(outputPath, prettyJson + System.lineSeparator(), StandardCharsets.UTF_8);
            return outputPath;
        } catch (IOException ex) {
            throw new UncheckedIOException("Failed to write JSON test output: " + outputPath, ex);
        }
    }
}
