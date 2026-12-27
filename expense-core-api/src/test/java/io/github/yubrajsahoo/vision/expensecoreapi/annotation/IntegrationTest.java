package io.github.yubrajsahoo.vision.expensecoreapi.annotation;

import org.junit.jupiter.api.Tag;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Meta-annotation for manual integration tests under {@code .../integration/**}.
 *
 * @author Yubraj Sahoo
 * @since 2026-12-17
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Tag("integration")
@SpringBootTest
@ActiveProfiles("integration-test")
@TestPropertySource(locations = "classpath:integration-test.properties")
public @interface IntegrationTest {
}
