CREATE TABLE audit_log (
    id UUID PRIMARY KEY,
    user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    action VARCHAR(100) NOT NULL,
    entity_type VARCHAR(50) NOT NULL,
    entity_id UUID,
    metadata JSONB,
    ip_address INET,
    user_agent VARCHAR(512),
    occurred_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_audit_user_date
    ON audit_log(user_id, occurred_at DESC);
CREATE INDEX idx_audit_entity
    ON audit_log(entity_type, entity_id);
CREATE INDEX idx_audit_action
    ON audit_log(action);
CREATE INDEX idx_audit_date
    ON audit_log(occurred_at DESC);
