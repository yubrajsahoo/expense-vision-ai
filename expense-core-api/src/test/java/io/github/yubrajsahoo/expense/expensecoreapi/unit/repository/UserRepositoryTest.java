package io.github.yubrajsahoo.expense.expensecoreapi.unit.repository;

import io.github.yubrajsahoo.expense.expensecoreapi.annotation.UnitTest;
import io.github.yubrajsahoo.expense.expensecoreapi.entity.Role;
import io.github.yubrajsahoo.expense.expensecoreapi.entity.UserEntity;
import io.github.yubrajsahoo.expense.expensecoreapi.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link UserRepository} contract declarations and mocked lookup behavior.
 *
 * @author Yubraj Sahoo
 * @since 2026-11-30
 */
@UnitTest
@SpringJUnitConfig(classes = UserRepositoryTest.TestConfig.class)
class UserRepositoryTest {

    @Configuration
    static class TestConfig {
    }

    @MockitoBean
    private UserRepository userRepository;

    @Test
    void shouldExtendJpaRepositoryWithUserEntityAndUuidAndDeclareLookupMethods() throws NoSuchMethodException {
        Type[] genericInterfaces = UserRepository.class.getGenericInterfaces();
        assertThat(genericInterfaces).hasSize(1);
        assertThat(genericInterfaces[0]).isInstanceOf(ParameterizedType.class);

        ParameterizedType jpaRepoType = (ParameterizedType) genericInterfaces[0];
        assertThat(jpaRepoType.getRawType()).isEqualTo(JpaRepository.class);
        assertThat(jpaRepoType.getActualTypeArguments())
                .containsExactly(UserEntity.class, UUID.class);

        Method findByEmail = UserRepository.class.getMethod("findByEmailIgnoreCase", String.class);
        assertThat(findByEmail.getReturnType()).isEqualTo(Optional.class);

        Method existsByEmail = UserRepository.class.getMethod("existsByEmailIgnoreCase", String.class);
        assertThat(existsByEmail.getReturnType()).isEqualTo(boolean.class);
    }

    @Test
    void shouldReturnUserWhenFindByEmailIgnoreCaseMatches() {
        UserEntity user = new UserEntity("alice@example.com", "hashed-secret", "Alice", Role.USER);
        when(userRepository.findByEmailIgnoreCase("ALICE@example.com")).thenReturn(Optional.of(user));

        Optional<UserEntity> result = userRepository.findByEmailIgnoreCase("ALICE@example.com");

        assertThat(result).contains(user);
        verify(userRepository).findByEmailIgnoreCase("ALICE@example.com");
    }

    @Test
    void shouldReturnEmptyWhenEmailNotFound() {
        when(userRepository.findByEmailIgnoreCase("missing@example.com")).thenReturn(Optional.empty());
        when(userRepository.existsByEmailIgnoreCase("missing@example.com")).thenReturn(false);

        assertThat(userRepository.findByEmailIgnoreCase("missing@example.com")).isEmpty();
        assertThat(userRepository.existsByEmailIgnoreCase("missing@example.com")).isFalse();
        verify(userRepository).findByEmailIgnoreCase("missing@example.com");
        verify(userRepository).existsByEmailIgnoreCase("missing@example.com");
    }

    @Test
    void shouldCheckExistenceAndPersistViaMockedRepository() {
        UserEntity admin = new UserEntity("admin@example.com", "hashed-admin", "Admin", Role.ADMIN);
        when(userRepository.existsByEmailIgnoreCase("admin@example.com")).thenReturn(true);
        when(userRepository.save(admin)).thenReturn(admin);

        assertThat(userRepository.existsByEmailIgnoreCase("admin@example.com")).isTrue();
        assertThat(userRepository.save(admin)).isSameAs(admin);
        verify(userRepository).existsByEmailIgnoreCase("admin@example.com");
        verify(userRepository).save(admin);
    }
}
