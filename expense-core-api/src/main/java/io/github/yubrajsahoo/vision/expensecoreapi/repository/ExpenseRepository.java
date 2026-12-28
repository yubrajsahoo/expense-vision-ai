package io.github.yubrajsahoo.vision.expensecoreapi.repository;

import io.github.yubrajsahoo.vision.expensecoreapi.entity.Expense;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Spring Data JPA repository for persisting and querying {@link Expense} records.
 *
 * @author Yubraj Sahoo
 * @since 2026-12-27
 */
public interface ExpenseRepository extends JpaRepository<Expense, UUID> {
}
