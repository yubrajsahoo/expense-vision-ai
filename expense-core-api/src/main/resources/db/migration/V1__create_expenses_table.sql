CREATE TABLE expenses (
    id               UUID PRIMARY KEY,
    merchant_name    VARCHAR(255),
    amount           NUMERIC(12, 2),
    transaction_date DATE,
    payment_method   VARCHAR(50),
    utr_number       VARCHAR(100),
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at       TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT chk_expenses_amount_non_negative CHECK (amount IS NULL OR amount >= 0)
);

CREATE INDEX idx_expenses_transaction_date ON expenses (transaction_date);
CREATE INDEX idx_expenses_utr_number ON expenses (utr_number);
