CREATE TABLE transaction_categories (
    id UUID PRIMARY KEY,
    user_id UUID REFERENCES users(id) ON DELETE CASCADE,
    name VARCHAR(100) NOT NULL,
    icon VARCHAR(50),
    color VARCHAR(7),
    is_income BOOLEAN NOT NULL DEFAULT FALSE,
    is_system BOOLEAN NOT NULL DEFAULT FALSE,
    monthly_budget_cents BIGINT,
    sort_order INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),

    CONSTRAINT categories_color_hex CHECK (color IS NULL OR color ~ '^#[0-9A-Fa-f]{6}$'),
    CONSTRAINT categories_user_or_system CHECK (
        (is_system = TRUE AND user_id IS NULL) OR
        (is_system = FALSE AND user_id IS NOT NULL)
    ),
    CONSTRAINT categories_budget_positive CHECK (
        monthly_budget_cents IS NULL OR monthly_budget_cents > 0
    ),
    CONSTRAINT categories_no_budget_on_income CHECK (
        is_income = FALSE OR monthly_budget_cents IS NULL
    )
);

CREATE INDEX idx_categories_user ON transaction_categories(user_id)
    WHERE is_system = FALSE;
CREATE INDEX idx_categories_system ON transaction_categories(is_system)
    WHERE is_system = TRUE;
CREATE INDEX idx_categories_with_budget
    ON transaction_categories(user_id, monthly_budget_cents)
    WHERE monthly_budget_cents IS NOT NULL;


CREATE TABLE transactions (
    id UUID PRIMARY KEY,
    account_id UUID NOT NULL REFERENCES accounts(id) ON DELETE CASCADE,
    external_id VARCHAR(255),
    amount_cents BIGINT NOT NULL,
    transaction_date DATE NOT NULL,
    value_date DATE,
    label VARCHAR(500) NOT NULL,
    counterparty_name VARCHAR(255),
    raw_description TEXT,
    category_id UUID REFERENCES transaction_categories(id) ON DELETE SET NULL,
    user_category_override BOOLEAN NOT NULL DEFAULT FALSE,
    transaction_type VARCHAR(30) NOT NULL,
    is_pending BOOLEAN NOT NULL DEFAULT FALSE,
    is_recurring BOOLEAN NOT NULL DEFAULT FALSE,
    bridge_payload JSONB,
    notes TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    deleted_at TIMESTAMP WITH TIME ZONE,

    CONSTRAINT transactions_amount_not_zero CHECK (amount_cents != 0),
    CONSTRAINT transactions_type CHECK (transaction_type IN (
        'DEBIT', 'CREDIT', 'TRANSFER', 'FEE', 'INTEREST', 'REFUND', 'RECURRING', 'OTHER'
    )),
    CONSTRAINT transactions_date_not_far_future
        CHECK (transaction_date <= CURRENT_DATE + INTERVAL '7 days')
);

CREATE UNIQUE INDEX idx_transactions_external_unique
    ON transactions(account_id, external_id)
    WHERE external_id IS NOT NULL;
CREATE INDEX idx_transactions_account_date
    ON transactions(account_id, transaction_date DESC)
    WHERE deleted_at IS NULL;
CREATE INDEX idx_transactions_category
    ON transactions(category_id)
    WHERE deleted_at IS NULL;
CREATE INDEX idx_transactions_pending
    ON transactions(account_id)
    WHERE is_pending = TRUE;
CREATE INDEX idx_transactions_date
    ON transactions(transaction_date DESC)
    WHERE deleted_at IS NULL;
