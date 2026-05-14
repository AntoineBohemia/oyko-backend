CREATE TABLE bridge_connections (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    bridge_item_id VARCHAR(100) NOT NULL UNIQUE,
    bank_id VARCHAR(50),
    bank_name VARCHAR(200),
    status VARCHAR(30) NOT NULL,
    access_token_encrypted TEXT,
    refresh_token_encrypted TEXT,
    token_expires_at TIMESTAMP WITH TIME ZONE,
    last_sync_at TIMESTAMP WITH TIME ZONE,
    last_sync_status VARCHAR(30),
    last_error_message TEXT,
    consent_expires_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),

    CONSTRAINT bridge_connections_status CHECK (status IN (
        'PENDING', 'ACTIVE', 'EXPIRED', 'ERROR', 'REVOKED'
    )),
    CONSTRAINT bridge_connections_sync_status CHECK (
        last_sync_status IS NULL OR last_sync_status IN (
            'SUCCESS', 'PARTIAL', 'FAILED'
        )
    )
);

CREATE INDEX idx_bridge_connections_user ON bridge_connections(user_id);
CREATE INDEX idx_bridge_connections_status ON bridge_connections(status);
CREATE INDEX idx_bridge_connections_consent
    ON bridge_connections(consent_expires_at)
    WHERE status = 'ACTIVE';


CREATE TABLE bridge_webhooks_received (
    id UUID PRIMARY KEY,
    bridge_connection_id UUID REFERENCES bridge_connections(id) ON DELETE SET NULL,
    event_type VARCHAR(100) NOT NULL,
    payload JSONB NOT NULL,
    signature_valid BOOLEAN NOT NULL,
    processed_at TIMESTAMP WITH TIME ZONE,
    processing_error TEXT,
    received_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_webhooks_received_at ON bridge_webhooks_received(received_at DESC);
CREATE INDEX idx_webhooks_unprocessed
    ON bridge_webhooks_received(received_at)
    WHERE processed_at IS NULL;
CREATE INDEX idx_webhooks_event_type ON bridge_webhooks_received(event_type);
