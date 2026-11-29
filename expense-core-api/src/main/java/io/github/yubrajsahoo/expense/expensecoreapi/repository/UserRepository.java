package io.github.yubrajsahoo.expense.expensecoreapi.repository;

import io.github.yubrajsahoo.expense.expensecoreapi.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data JPA repository for {@link UserEntity} persistence operations.
 *
 * @author Yubraj Sahoo
 * @since 2026-11-30
 */
public interface UserRepository extends JpaRepository<UserEntity, UUID> {

    /**
     * Finds a user by email address using case-insensitive matching.
     *
     * @param email the email address to search for
     * @return an {@link Optional} containing the matching user, or empty if none found
     */
    Optional<UserEntity> findByEmailIgnoreCase(String email);

    /**
     * Checks whether any user exists with the given email address (case-insensitive).
     *
     * @param email the email address to check
     * @return {@code true} if a user with the email exists, {@code false} otherwise
     */
    boolean existsByEmailIgnoreCase(String email);
}
