SET search_path TO app, public;

CREATE TABLE IF NOT EXISTS app.sync_changes (
    change_id bigserial PRIMARY KEY,
    trip_id uuid NOT NULL REFERENCES app.trips(id) ON DELETE CASCADE,
    entity_type text NOT NULL CHECK (
        entity_type IN (
            'trip', 'trip_member', 'destination', 'itinerary_day', 'activity',
            'expense', 'expense_split', 'booking', 'checklist_item', 'attachment', 'reminder'
        )
    ),
    entity_id uuid NOT NULL,
    operation text NOT NULL CHECK (operation IN ('UPSERT', 'DELETE')),
    entity_version bigint NOT NULL,
    changed_by_user_id uuid REFERENCES app.users(id) ON DELETE SET NULL,
    payload jsonb NOT NULL,
    changed_at timestamptz NOT NULL DEFAULT clock_timestamp()
);

CREATE INDEX IF NOT EXISTS idx_sync_changes_trip_cursor
    ON app.sync_changes (trip_id, change_id ASC);

CREATE INDEX IF NOT EXISTS idx_sync_changes_cursor
    ON app.sync_changes (change_id ASC);

CREATE TABLE IF NOT EXISTS app.idempotency_keys (
    idempotency_key text NOT NULL,
    user_id uuid NOT NULL REFERENCES app.users(id) ON DELETE CASCADE,
    request_hash text NOT NULL,
    response_status integer NOT NULL,
    response_body jsonb NOT NULL,
    created_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    expires_at timestamptz NOT NULL DEFAULT (clock_timestamp() + interval '48 hours'),
    PRIMARY KEY (user_id, idempotency_key)
);

CREATE INDEX IF NOT EXISTS idx_idempotency_keys_expires
    ON app.idempotency_keys (expires_at);

CREATE TABLE IF NOT EXISTS app.consents (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id uuid NOT NULL REFERENCES app.users(id) ON DELETE CASCADE,
    policy_version text NOT NULL,
    purpose text NOT NULL CHECK (
        purpose IN ('termos_uso', 'privacidade_lgpd', 'sincronizacao_nuvem', 'notificacoes_push')
    ),
    granted boolean NOT NULL,
    ip_truncated text,
    user_agent text,
    recorded_at timestamptz NOT NULL DEFAULT clock_timestamp()
);

CREATE INDEX IF NOT EXISTS idx_consents_user_recorded
    ON app.consents (user_id, recorded_at DESC);

CREATE TABLE IF NOT EXISTS app.audit_log (
    id bigserial PRIMARY KEY,
    actor_user_id uuid,
    trip_id uuid,
    event_action text NOT NULL CHECK (
        event_action IN (
            'AUTH_LOGIN', 'AUTH_REFRESH_REVOKED', 'TRIP_CREATED', 'TRIP_DELETED',
            'MEMBER_INVITED', 'LGPD_DATA_EXPORTED', 'LGPD_SOFT_DELETE_REQUESTED', 'LGPD_HARD_PURGE_COMPLETED'
        )
    ),
    metadata jsonb NOT NULL DEFAULT '{}'::jsonb,
    occurred_at timestamptz NOT NULL DEFAULT clock_timestamp()
);

CREATE INDEX IF NOT EXISTS idx_audit_log_actor_occurred
    ON app.audit_log (actor_user_id, occurred_at DESC);

CREATE INDEX IF NOT EXISTS idx_audit_log_trip_occurred
    ON app.audit_log (trip_id, occurred_at DESC)
    WHERE trip_id IS NOT NULL;

GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA app TO app_rw;
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA app TO app_rw;
GRANT SELECT ON ALL TABLES IN SCHEMA app TO app_ro;
