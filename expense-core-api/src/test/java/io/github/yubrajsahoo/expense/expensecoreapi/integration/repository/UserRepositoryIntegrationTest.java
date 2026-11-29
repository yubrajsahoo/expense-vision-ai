package io.github.yubrajsahoo.expense.expensecoreapi.integration.repository;

import io.github.yubrajsahoo.expense.expensecoreapi.annotation.IntegrationTest;
import io.github.yubrajsahoo.expense.expensecoreapi.entity.Role;
import io.github.yubrajsahoo.expense.expensecoreapi.entity.UserEntity;
import io.github.yubrajsahoo.expense.expensecoreapi.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Integration tests verifying {@link UserRepository} JPA queries, auditing, and database constraints.
 *
 * @author Yubraj Sahoo
 * @since 2026-11-30
 */
@IntegrationTest
@DataJpaTest
class UserRepositoryIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void shouldPersistUserWithGeneratedUuidAndAuditingTimestamps() {
        UserEntity user = new UserEntity(
                "alice@example.com",
                "$2a$10$syntheticBcryptHashValue1234567890",
                "Alice Synthetic",
                Role.USER
        );

        UserEntity saved = userRepository.saveAndFlush(user);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getEmail()).isEqualTo("alice@example.com");
        assertThat(saved.getRole()).isEqualTo(Role.USER);
        assertThat(saved.isEnabled()).isTrue();
        assertThat(saved.isAccountLocked()).isFalse();
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isAfterOrEqualTo(saved.getCreatedAt());
    }

    @Test
    void shouldUpdateUpdatedAtWithoutChangingCreatedAt() throws InterruptedException {
        UserEntity user = new UserEntity(
                "bob@example.com",
                "$2a$10$syntheticBcryptHashValue1234567890",
                "Bob Synthetic",
                Role.USER
        );
        UserEntity saved = userRepository.saveAndFlush(user);
        Instant initialCreatedAt = saved.getCreatedAt();
        Instant initialUpdatedAt = saved.getUpdatedAt();

        Thread.sleep(15);
        saved.setFullName("Bob Updated");
        saved.setRole(Role.ADMIN);
        UserEntity updated = userRepository.saveAndFlush(saved);

        assertThat(updated.getCreatedAt()).isEqualTo(initialCreatedAt);
        assertThat(updated.getUpdatedAt()).isAfter(initialUpdatedAt);
        assertThat(updated.getRole()).isEqualTo(Role.ADMIN);
    }

    @Test
    void shouldFindAndCheckExistenceByEmailIgnoreCase() {
        UserEntity user = new UserEntity(
                "charlie@example.com",
                "$2a$10$syntheticBcryptHashValue1234567890",
                "Charlie Synthetic",
                Role.ADMIN
        );
        userRepository.saveAndFlush(user);
        entityManager.clear();

        Optional<UserEntity> found = userRepository.findByEmailIgnoreCase("CHARLIE@EXAMPLE.COM");

        assertThat(found).isPresent();
        assertThat(found.get().getRole()).isEqualTo(Role.ADMIN);
        assertThat(userRepository.existsByEmailIgnoreCase("Charlie@Example.Com")).isTrue();
        assertThat(userRepository.existsByEmailIgnoreCase("missing@example.com")).isFalse();
    }

    @Test
    void shouldRejectDuplicateEmailConstraintViolation() {
        UserEntity first = new UserEntity(
                "duplicate@example.com",
                "$2a$10$syntheticBcryptHashValue1234567890",
                "First User",
                Role.USER
        );
        userRepository.saveAndFlush(first);

        UserEntity second = new UserEntity(
                "DUPLICATE@example.com",
                "$2a$10$syntheticBcryptHashValue0987654321",
                "Second User",
                Role.USER
        );

        assertThatThrownBy(() -> userRepository.saveAndFlush(second))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldRejectNullRequiredFields() {
        UserEntity missingPassword = new UserEntity(
                "nopass@example.com",
                null,
                "No Password",
                Role.USER
        );

        assertThatThrownBy(() -> userRepository.saveAndFlush(missingPassword))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldStoreRoleAsStringInDatabase() {
        UserEntity user = new UserEntity(
                "privacy@example.com",
                "$2a$10$superSecretHashDoNotLog",
                "Privacy User",
                Role.ADMIN
        );
        UserEntity saved = userRepository.saveAndFlush(user);

        String persistedRole = (String) entityManager.getEntityManager()
                .createNativeQuery("SELECT role FROM app_users WHERE id = :id")
                .setParameter("id", saved.getId())
                .getSingleResult();

        assertThat(persistedRole).isEqualTo("ADMIN");
    }
}
