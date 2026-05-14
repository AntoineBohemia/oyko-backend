CREATE TABLE recurring_charges (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    name VARCHAR(200) NOT NULL,
    description TEXT,
    amount_cents BIGINT NOT NULL,
    frequency VARCHAR(20) NOT NULL,
    day_of_month INTEGER,
    month_of_year INTEGER,
    category_id UUID REFERENCES transaction_categories(id) ON DELETE SET NULL,
    account_id UUID REFERENCES accounts(id) ON DELETE SET NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    start_date DATE,
    end_date DATE,
    next_occurrence_date DATE,
    notes TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    deleted_at TIMESTAMP WITH TIME ZONE,

    CONSTRAINT recurring_amount_positive CHECK (amount_cents > 0),
    CONSTRAINT recurring_frequency CHECK (frequency IN (
        'MONTHLY', 'QUARTERLY', 'SEMI_ANNUAL', 'ANNUAL'
    )),
    CONSTRAINT recurring_day_valid CHECK (
        day_of_month IS NULL OR (day_of_month BETWEEN 1 AND 31)
    ),
    CONSTRAINT recurring_month_valid CHECK (
        month_of_year IS NULL OR (month_of_year BETWEEN 1 AND 12)
    ),
    CONSTRAINT recurring_dates_consistent CHECK (
        start_date IS NULL OR end_date IS NULL OR start_date <= end_date
    )
);

CREATE INDEX idx_recurring_user_active
    ON recurring_charges(user_id)
    WHERE deleted_at IS NULL AND is_active = TRUE;
CREATE INDEX idx_recurring_next_occurrence
    ON recurring_charges(next_occurrence_date)
    WHERE is_active = TRUE AND deleted_at IS NULL;
CREATE INDEX idx_recurring_category
    ON recurring_charges(category_id)
    WHERE deleted_at IS NULL;
