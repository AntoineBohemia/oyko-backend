CREATE TABLE accounts (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    bridge_connection_id UUID REFERENCES bridge_connections(id) ON DELETE SET NULL,
    external_id VARCHAR(255),
    name VARCHAR(200) NOT NULL,
    bank_name VARCHAR(200),
    account_type VARCHAR(50) NOT NULL,
    iban VARCHAR(34),
    balance_cents BIGINT NOT NULL DEFAULT 0,
    is_manual BOOLEAN NOT NULL DEFAULT FALSE,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    last_sync_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    deleted_at TIMESTAMP WITH TIME ZONE,

    CONSTRAINT accounts_type CHECK (account_type IN (
        'CHECKING', 'SAVINGS', 'CREDIT_CARD', 'CASH', 'INVESTMENT', 'LOAN', 'OTHER'
    )),
    CONSTRAINT accounts_external_id_when_bridge CHECK (
        (bridge_connection_id IS NULL) OR (external_id IS NOT NULL)
    )
);

CREATE INDEX idx_accounts_user ON accounts(user_id) WHERE deleted_at IS NULL;
CREATE INDEX idx_accounts_bridge ON accounts(bridge_connection_id);
CREATE UNIQUE INDEX idx_accounts_bridge_external_unique
    ON accounts(bridge_connection_id, external_id)
    WHERE external_id IS NOT NULL;


CREATE TABLE account_balances_history (
    id UUID PRIMARY KEY,
    account_id UUID NOT NULL REFERENCES accounts(id) ON DELETE CASCADE,
    balance_cents BIGINT NOT NULL,
    recorded_at TIMESTAMP WITH TIME ZONE NOT NULL,
    source VARCHAR(20) NOT NULL,

    CONSTRAINT balances_history_source CHECK (source IN ('SYNC', 'MANUAL', 'COMPUTED'))
);

CREATE INDEX idx_balances_history_account_date
    ON account_balances_history(account_id, recorded_at DESC);
