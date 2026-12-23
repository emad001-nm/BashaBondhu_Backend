CREATE TABLE admin_audit_logs (
    id BINARY(16) NOT NULL,
    actor_id BINARY(16) NOT NULL,
    action_type VARCHAR(80) NOT NULL,
    entity_type VARCHAR(80) NOT NULL,
    entity_id VARCHAR(64) NOT NULL,
    previous_value VARCHAR(2000) NULL,
    new_value VARCHAR(2000) NULL,
    remote_address VARCHAR(64) NULL,
    occurred_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT pk_admin_audit_logs PRIMARY KEY (id),
    CONSTRAINT fk_admin_audit_actor FOREIGN KEY (actor_id) REFERENCES users (id)
);
CREATE INDEX ix_admin_audit_actor_time ON admin_audit_logs (actor_id, occurred_at);
CREATE INDEX ix_admin_audit_entity_time ON admin_audit_logs (entity_type, entity_id, occurred_at);
