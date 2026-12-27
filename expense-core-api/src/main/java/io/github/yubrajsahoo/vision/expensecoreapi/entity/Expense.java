package io.github.yubrajsahoo.vision.expensecoreapi.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * JPA entity representing an extracted financial expense record stored in the database.
 *
 * @author Yubraj Sahoo
 * @since 2026-12-27
 */
@Entity
@Table(
        name = "expenses",
        indexes = {
                @Index(name = "idx_expenses_transaction_date", columnList = "transaction_date"),
                @Index(name = "idx_expenses_utr_number", columnList = "utr_number")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Expense {

    /** Primary key generated as a UUID. */
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    /** Extracted merchant or recipient name, if identified. */
    @Column(name = "merchant_name", length = 255)
    private String merchantName;

    /** Total transaction amount with precision 12 and scale 2, if identified. */
    @Column(name = "amount", precision = 12, scale = 2)
    private BigDecimal amount;

    /** Transaction date extracted from the receipt or screenshot, if valid. */
    @Column(name = "transaction_date")
    private LocalDate transactionDate;

    /** Payment method used for the transaction (e.g., {@code UPI}, {@code Card}, {@code Cash}). */
    @Column(name = "payment_method", length = 50)
    private String paymentMethod;

    /** Unique Transaction Reference (UTR) identifier for UPI payments, if present. */
    @Column(name = "utr_number", length = 100)
    private String utrNumber;

    /** UTC timestamp when the expense record was initially persisted. */
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /** UTC timestamp when the expense record was last updated. */
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    /**
     * Populates creation and update timestamps before initial insert.
     */
    @PrePersist
    public void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    /**
     * Refreshes the update timestamp before modifying an existing record.
     */
    @PreUpdate
    public void onUpdate() {
        this.updatedAt = Instant.now();
    }
}
