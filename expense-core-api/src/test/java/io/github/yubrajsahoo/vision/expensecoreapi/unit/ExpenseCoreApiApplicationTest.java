package io.github.yubrajsahoo.vision.expensecoreapi.unit;

import io.github.yubrajsahoo.vision.expensecoreapi.ExpenseCoreApiApplication;
import io.github.yubrajsahoo.vision.expensecoreapi.annotation.UnitTest;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

/**
 * Unit tests for {@link ExpenseCoreApiApplication} bootstrap metadata and startup delegation.
 *
 * @author Yubraj Sahoo
 * @since 2026-12-17
 */
@UnitTest
class ExpenseCoreApiApplicationTest {

    /**
     * Verifies that {@link ExpenseCoreApiApplication} carries {@link SpringBootApplication}
     * and can be instantiated.
     */
    @Test
    void shouldBeAnnotatedWithSpringBootApplicationAndInstantiable() {
        SpringBootApplication annotation =
                ExpenseCoreApiApplication.class.getAnnotation(SpringBootApplication.class);

        assertThat(annotation).isNotNull();
        assertThat(new ExpenseCoreApiApplication()).isNotNull();
    }

    /**
     * Verifies that {@link ExpenseCoreApiApplication#main(String[])} delegates startup
     * to {@link SpringApplication#run(Class, String...)}.
     */
    @Test
    void shouldDelegateMainToSpringApplicationRun() {
        String[] args = {"--spring.profiles.active=test"};
        ConfigurableApplicationContext context = mock(ConfigurableApplicationContext.class);

        try (MockedStatic<SpringApplication> springApplication = mockStatic(SpringApplication.class)) {
            springApplication
                    .when(() -> SpringApplication.run(ExpenseCoreApiApplication.class, args))
                    .thenReturn(context);

            ExpenseCoreApiApplication.main(args);

            springApplication.verify(
                    () -> SpringApplication.run(ExpenseCoreApiApplication.class, args)
            );
        }
    }
}
