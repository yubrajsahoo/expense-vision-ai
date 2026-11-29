package io.github.yubrajsahoo.expense.expensecoreapi.entity;

/**
 * Authorization roles assigned to application users.
 *
 * @author Yubraj Sahoo
 * @since 2026-11-30
 */
public enum Role {
    /** Standard authenticated user with personal expense access. */
    USER,
    /** Platform administrator with elevated management privileges. */
    ADMIN
}
