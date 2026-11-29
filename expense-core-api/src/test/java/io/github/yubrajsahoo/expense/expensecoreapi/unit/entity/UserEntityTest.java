package io.github.yubrajsahoo.expense.expensecoreapi.unit.entity;

import io.github.yubrajsahoo.expense.expensecoreapi.annotation.UnitTest;
import io.github.yubrajsahoo.expense.expensecoreapi.entity.Role;
import io.github.yubrajsahoo.expense.expensecoreapi.entity.UserEntity;
import org.hibernate.proxy.HibernateProxy;
import org.hibernate.proxy.LazyInitializer;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;

/**
 * Unit tests for {@link UserEntity} covering normalization, lifecycle hooks, masking, and equality.
 *
 * @author Yubraj Sahoo
 * @since 2026-11-30
 */
@UnitTest
class UserEntityTest {

    private static final class TestableUserEntity extends UserEntity {
        private TestableUserEntity() {
            super();
        }

        private TestableUserEntity(String email, String password, String fullName, Role role) {
            super(email, password, fullName, role);
        }

        void triggerOnCreate() {
            onCreate();
        }

        void triggerOnUpdate() {
            onUpdate();
        }
    }

    private static final class TestUserProxy extends UserEntity implements HibernateProxy {
        private final transient LazyInitializer lazyInitializer;

        private TestUserProxy(Class<?> persistentClass) {
            super();
            this.lazyInitializer = mock(LazyInitializer.class);
            doReturn(persistentClass).when(this.lazyInitializer).getPersistentClass();
        }

        @Override
        public Object writeReplace() {
            return this;
        }

        @Override
        public LazyInitializer getHibernateLazyInitializer() {
            return lazyInitializer;
        }
    }

    @Test
    void shouldConstructWithNormalizedEmailAndDefaultRoleWhenNull() {
        UserEntity admin = new UserEntity("  Alice@Example.COM ", "hash1", "Alice", Role.ADMIN);
        assertThat(admin.getEmail()).isEqualTo("alice@example.com");
        assertThat(admin.getPassword()).isEqualTo("hash1");
        assertThat(admin.getFullName()).isEqualTo("Alice");
        assertThat(admin.getRole()).isEqualTo(Role.ADMIN);
        assertThat(admin.isEnabled()).isTrue();
        assertThat(admin.isAccountLocked()).isFalse();

        UserEntity defaultRoleUser = new UserEntity(null, "hash2", "Bob", null);
        assertThat(defaultRoleUser.getEmail()).isNull();
        assertThat(defaultRoleUser.getRole()).isEqualTo(Role.USER);
    }

    @Test
    void shouldNormalizeEmailAndDefaultRoleOnSetters() {
        TestableUserEntity user = new TestableUserEntity();
        user.setEmail("  Mixed@Domain.COM  ");
        user.setRole(null);
        user.setPassword("secret-hash");
        user.setFullName("Test User");
        user.setEnabled(false);
        user.setAccountLocked(true);

        assertThat(user.getEmail()).isEqualTo("mixed@domain.com");
        assertThat(user.getRole()).isEqualTo(Role.USER);
        assertThat(user.getPassword()).isEqualTo("secret-hash");
        assertThat(user.getFullName()).isEqualTo("Test User");
        assertThat(user.isEnabled()).isFalse();
        assertThat(user.isAccountLocked()).isTrue();

        user.setRole(Role.ADMIN);
        assertThat(user.getRole()).isEqualTo(Role.ADMIN);
        user.setEmail(null);
        assertThat(user.getEmail()).isNull();
    }

    @Test
    void shouldManageLifecycleTimestampsAndNormalizeEmailOnHooks() throws InterruptedException {
        TestableUserEntity user = new TestableUserEntity("  Hook@Example.COM ", "hash", "Hook", Role.USER);
        user.setEmail("  UpdatedHook@Example.COM ");

        user.triggerOnCreate();
        Instant created = user.getCreatedAt();
        Instant firstUpdated = user.getUpdatedAt();

        assertThat(user.getEmail()).isEqualTo("updatedhook@example.com");
        assertThat(created).isNotNull();
        assertThat(firstUpdated).isEqualTo(created);

        Thread.sleep(10);
        user.setEmail("  SecondHook@Example.COM ");
        user.triggerOnUpdate();

        assertThat(user.getEmail()).isEqualTo("secondhook@example.com");
        assertThat(user.getCreatedAt()).isEqualTo(created);
        assertThat(user.getUpdatedAt()).isAfter(firstUpdated);
    }

    @Test
    void shouldMaskSensitiveFieldsInToString() throws Exception {
        UserEntity user = new UserEntity("secret@example.com", "my-secret-hash", "Secret Name", Role.ADMIN);
        UUID id = UUID.randomUUID();
        setId(user, id);

        String rendered = user.toString();

        assertThat(rendered)
                .contains(id.toString())
                .contains("role=ADMIN")
                .contains("enabled=true")
                .contains("accountLocked=false")
                .doesNotContain("my-secret-hash")
                .doesNotContain("secret@example.com")
                .doesNotContain("Secret Name");
    }

    @Test
    void shouldFollowJpaEntityEqualsAndHashCodeContract() throws Exception {
        UserEntity transientA = new UserEntity("a@example.com", "h", "A", Role.USER);
        UserEntity transientB = new UserEntity("b@example.com", "h", "B", Role.USER);

        assertThat(transientA.equals(transientA)).isTrue();
        assertThat(transientA.equals(null)).isFalse();
        assertThat(transientA.equals("not-a-user")).isFalse();
        assertThat(transientA.equals(transientB)).isFalse();
        assertThat(transientA.hashCode()).isEqualTo(UserEntity.class.hashCode());

        UUID id1 = UUID.randomUUID();
        UUID id2 = UUID.randomUUID();
        setId(transientA, id1);
        assertThat(transientA.equals(transientB)).isFalse();

        setId(transientB, id1);
        assertThat(transientA.equals(transientB)).isTrue();

        setId(transientB, id2);
        assertThat(transientA.equals(transientB)).isFalse();

        TestUserProxy proxy = new TestUserProxy(UserEntity.class);
        assertThat(transientA.equals(proxy)).isFalse();
        assertThat(proxy.hashCode()).isEqualTo(UserEntity.class.hashCode());

        setId(proxy, id1);
        assertThat(transientA.equals(proxy)).isTrue();
        assertThat(proxy.equals(transientA)).isTrue();

        TestUserProxy differentProxy = new TestUserProxy(String.class);
        assertThat(transientA.equals(differentProxy)).isFalse();

        TestableUserEntity subclassUser = new TestableUserEntity("sub@example.com", "h", "Sub", Role.USER);
        setId(subclassUser, id1);
        assertThat(transientA.equals(subclassUser)).isFalse();
    }

    private static void setId(UserEntity entity, UUID id) throws Exception {
        Field idField = UserEntity.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(entity, id);
    }
}
