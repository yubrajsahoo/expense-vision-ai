package io.github.yubrajsahoo.expense.expensecoreapi.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.proxy.HibernateProxy;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

/**
 * JPA entity representing an authenticated application user stored in the database.
 *
 * @author Yubraj Sahoo
 * @since 2026-11-30
 */
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@ToString(onlyExplicitlyIncluded = true)
@Entity
@Table(
        name = "app_users",
        indexes = {
                @Index(name = "idx_app_users_email", columnList = "email", unique = true)
        }
)
public class UserEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    @Setter(AccessLevel.NONE)
    @ToString.Include
    private UUID id;

    @Column(name = "email", nullable = false, unique = true, length = 255)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String password;

    @Column(name = "full_name", nullable = false, length = 120)
    private String fullName;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 32)
    @ToString.Include
    private Role role = Role.USER;

    @Column(name = "enabled", nullable = false)
    @ToString.Include
    private boolean enabled = true;

    @Column(name = "account_locked", nullable = false)
    @ToString.Include
    private boolean accountLocked = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    @Setter(AccessLevel.NONE)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    @Setter(AccessLevel.NONE)
    private Instant updatedAt;

    /**
     * Creates a new user entity with normalized email and a default {@link Role#USER} when role is {@code null}.
     *
     * @param email    the user's email address (trimmed and lowercased)
     * @param password the encoded password hash
     * @param fullName the user's display full name
     * @param role     the assigned authorization role, defaulting to {@link Role#USER} if {@code null}
     */
    public UserEntity(String email, String password, String fullName, Role role) {
        this.email = normalizeEmail(email);
        this.password = password;
        this.fullName = fullName;
        this.role = role != null ? role : Role.USER;
    }

    /**
     * Normalizes the email address and initializes {@code createdAt} and {@code updatedAt} before insertion.
     */
    @PrePersist
    protected void onCreate() {
        this.email = normalizeEmail(this.email);
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    /**
     * Normalizes the email address and refreshes {@code updatedAt} before entity updates.
     */
    @PreUpdate
    protected void onUpdate() {
        this.email = normalizeEmail(this.email);
        this.updatedAt = Instant.now();
    }

    private static String normalizeEmail(String rawEmail) {
        return rawEmail == null ? null : rawEmail.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * Updates the user's email address after trimming whitespace and converting to lowercase.
     *
     * @param email the new email address, or {@code null}
     */
    public void setEmail(String email) {
        this.email = normalizeEmail(email);
    }

    /**
     * Updates the user's authorization role, falling back to {@link Role#USER} if {@code null}.
     *
     * @param role the role to assign, or {@code null} to default to {@link Role#USER}
     */
    public void setRole(Role role) {
        this.role = role != null ? role : Role.USER;
    }

    /**
     * Compares users by persistent entity class (unwrapping {@link HibernateProxy}) and non-null identifier.
     *
     * @param o the object to compare with
     * @return {@code true} if both references represent the same persisted user entity
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null) {
            return false;
        }
        Class<?> oEffectiveClass = o instanceof HibernateProxy proxy
                ? proxy.getHibernateLazyInitializer().getPersistentClass()
                : o.getClass();
        Class<?> thisEffectiveClass = this instanceof HibernateProxy proxy
                ? proxy.getHibernateLazyInitializer().getPersistentClass()
                : this.getClass();
        if (thisEffectiveClass != oEffectiveClass) {
            return false;
        }
        UserEntity other = (UserEntity) o;
        return id != null && Objects.equals(id, other.id);
    }

    /**
     * Returns a proxy-safe class-level hash code consistent across transient and persistent states.
     *
     * @return the effective entity class hash code
     */
    @Override
    public int hashCode() {
        return this instanceof HibernateProxy proxy
                ? proxy.getHibernateLazyInitializer().getPersistentClass().hashCode()
                : getClass().hashCode();
    }
}
