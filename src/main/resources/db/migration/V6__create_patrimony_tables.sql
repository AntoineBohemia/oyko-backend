CREATE TABLE patrimony_assets (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    name VARCHAR(200) NOT NULL,
    asset_type VARCHAR(50) NOT NULL,
    description TEXT,
    purchase_date DATE,
    purchase_amount_cents BIGINT,
    current_value_cents BIGINT NOT NULL,
    last_valuation_at TIMESTAMP WITH TIME ZONE,
    ticker VARCHAR(20),
    platform VARCHAR(100),
    quantity NUMERIC(20, 8),
    purchase_price_per_unit_cents BIGINT,
    metadata JSONB,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    image_url TEXT,
    notes TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    deleted_at TIMESTAMP WITH TIME ZONE,

    CONSTRAINT assets_type CHECK (asset_type IN (
        'REAL_ESTATE', 'STOCK', 'ETF', 'CRYPTO', 'BOND', 'FUND',
        'LIFE_INSURANCE', 'SAVINGS', 'OTHER'
    )),
    CONSTRAINT assets_value_positive CHECK (current_value_cents >= 0),
    CONSTRAINT assets_quantity_positive CHECK (
        quantity IS NULL OR quantity > 0
    ),
    CONSTRAINT assets_purchase_amount_positive CHECK (
        purchase_amount_cents IS NULL OR purchase_amount_cents > 0
    ),
    CONSTRAINT assets_purchase_price_positive CHECK (
        purchase_price_per_unit_cents IS NULL OR purchase_price_per_unit_cents > 0
    )
);

CREATE INDEX idx_assets_user_type
    ON patrimony_assets(user_id, asset_type)
    WHERE deleted_at IS NULL;
CREATE INDEX idx_assets_user_active
    ON patrimony_assets(user_id)
    WHERE deleted_at IS NULL AND is_active = TRUE;
CREATE INDEX idx_assets_ticker
    ON patrimony_assets(ticker)
    WHERE ticker IS NOT NULL AND deleted_at IS NULL;


CREATE TABLE patrimony_liabilities (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    name VARCHAR(200) NOT NULL,
    liability_type VARCHAR(50) NOT NULL,
    lender VARCHAR(200),
    initial_amount_cents BIGINT NOT NULL,
    current_amount_cents BIGINT NOT NULL,
    interest_rate_basis_points INTEGER,
    monthly_payment_cents BIGINT,
    start_date DATE,
    end_date DATE,
    day_of_month INTEGER,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    image_url TEXT,
    notes TEXT,
    metadata JSONB,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    deleted_at TIMESTAMP WITH TIME ZONE,

    CONSTRAINT liabilities_type CHECK (liability_type IN (
        'MORTGAGE', 'CONSUMER_LOAN', 'STUDENT_LOAN', 'AUTO_LOAN',
        'CREDIT_CARD_DEBT', 'OTHER'
    )),
    CONSTRAINT liabilities_initial_positive CHECK (initial_amount_cents > 0),
    CONSTRAINT liabilities_current_non_negative CHECK (current_amount_cents >= 0),
    CONSTRAINT liabilities_day_valid CHECK (
        day_of_month IS NULL OR (day_of_month BETWEEN 1 AND 31)
    ),
    CONSTRAINT liabilities_dates_consistent CHECK (
        start_date IS NULL OR end_date IS NULL OR start_date <= end_date
    )
);

CREATE INDEX idx_liabilities_user_active
    ON patrimony_liabilities(user_id)
    WHERE deleted_at IS NULL AND is_active = TRUE;
CREATE INDEX idx_liabilities_user_type
    ON patrimony_liabilities(user_id, liability_type)
    WHERE deleted_at IS NULL;
