SET search_path TO app, public;

CREATE TABLE IF NOT EXISTS app.users (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    email citext NOT NULL,
    full_name text NOT NULL CHECK (char_length(btrim(full_name)) BETWEEN 2 AND 120),
    avatar_url text,
    preferred_currency char(3) NOT NULL DEFAULT 'BRL' CHECK (preferred_currency ~ '^[A-Z]{3}$'),
    locale text NOT NULL DEFAULT 'pt-BR',
    version bigint NOT NULL DEFAULT 1 CHECK (version >= 1),
    created_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    updated_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    deleted_at timestamptz
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_users_email_active
    ON app.users (email)
    WHERE deleted_at IS NULL;

CREATE TRIGGER trg_users_touch
    BEFORE UPDATE ON app.users
    FOR EACH ROW
    EXECUTE FUNCTION app.fn_touch_updated_at_and_version();

CREATE TABLE IF NOT EXISTS app.auth_identities (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id uuid NOT NULL REFERENCES app.users(id) ON DELETE CASCADE,
    provider text NOT NULL CHECK (provider IN ('email_password', 'google')),
    provider_subject text NOT NULL,
    password_hash text,
    version bigint NOT NULL DEFAULT 1,
    created_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    updated_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    deleted_at timestamptz,
    CONSTRAINT chk_auth_password_required CHECK (
        (provider = 'email_password' AND password_hash IS NOT NULL) OR
        (provider = 'google')
    )
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_auth_identities_provider_subject
    ON app.auth_identities (provider, provider_subject)
    WHERE deleted_at IS NULL;

CREATE INDEX IF NOT EXISTS idx_auth_identities_user_id
    ON app.auth_identities (user_id)
    WHERE deleted_at IS NULL;

CREATE TRIGGER trg_auth_identities_touch
    BEFORE UPDATE ON app.auth_identities
    FOR EACH ROW
    EXECUTE FUNCTION app.fn_touch_updated_at_and_version();

CREATE TABLE IF NOT EXISTS app.refresh_tokens (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id uuid NOT NULL REFERENCES app.users(id) ON DELETE CASCADE,
    token_hash text NOT NULL UNIQUE,
    family_id uuid NOT NULL,
    replaced_by_id uuid REFERENCES app.refresh_tokens(id) ON DELETE SET NULL,
    expires_at timestamptz NOT NULL,
    revoked_at timestamptz,
    created_at timestamptz NOT NULL DEFAULT clock_timestamp()
);

CREATE INDEX IF NOT EXISTS idx_refresh_tokens_user_active
    ON app.refresh_tokens (user_id, expires_at)
    WHERE revoked_at IS NULL;

CREATE TABLE IF NOT EXISTS app.device_tokens (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id uuid NOT NULL REFERENCES app.users(id) ON DELETE CASCADE,
    fcm_token text NOT NULL UNIQUE,
    device_model text,
    platform text NOT NULL DEFAULT 'android' CHECK (platform IN ('android')),
    version bigint NOT NULL DEFAULT 1,
    created_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    updated_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    deleted_at timestamptz
);

CREATE INDEX IF NOT EXISTS idx_device_tokens_user_id
    ON app.device_tokens (user_id)
    WHERE deleted_at IS NULL;

CREATE TRIGGER trg_device_tokens_touch
    BEFORE UPDATE ON app.device_tokens
    FOR EACH ROW
    EXECUTE FUNCTION app.fn_touch_updated_at_and_version();

CREATE TABLE IF NOT EXISTS app.trips (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    owner_id uuid NOT NULL REFERENCES app.users(id) ON DELETE RESTRICT,
    title text NOT NULL CHECK (char_length(btrim(title)) BETWEEN 2 AND 140),
    destination_summary text NOT NULL CHECK (char_length(btrim(destination_summary)) BETWEEN 2 AND 200),
    start_date date NOT NULL,
    end_date date NOT NULL,
    traveler_count integer NOT NULL DEFAULT 1 CHECK (traveler_count BETWEEN 1 AND 100),
    total_budget numeric(14, 2) NOT NULL DEFAULT 0.00 CHECK (total_budget >= 0),
    currency char(3) NOT NULL DEFAULT 'BRL' CHECK (currency ~ '^[A-Z]{3}$'),
    cover_url text,
    status text NOT NULL DEFAULT 'planejada' CHECK (status IN ('rascunho', 'planejada', 'em_andamento', 'concluida')),
    tags text[] NOT NULL DEFAULT '{}',
    version bigint NOT NULL DEFAULT 1,
    created_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    updated_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    deleted_at timestamptz,
    CONSTRAINT chk_trips_date_range CHECK (end_date >= start_date)
);

CREATE INDEX IF NOT EXISTS idx_trips_owner_start_date
    ON app.trips (owner_id, start_date ASC)
    WHERE deleted_at IS NULL;

CREATE INDEX IF NOT EXISTS idx_trips_status_start_date
    ON app.trips (status, start_date ASC)
    WHERE deleted_at IS NULL;

CREATE TRIGGER trg_trips_touch
    BEFORE UPDATE ON app.trips
    FOR EACH ROW
    EXECUTE FUNCTION app.fn_touch_updated_at_and_version();

CREATE TABLE IF NOT EXISTS app.trip_members (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    trip_id uuid NOT NULL REFERENCES app.trips(id) ON DELETE CASCADE,
    user_id uuid REFERENCES app.users(id) ON DELETE SET NULL,
    display_name text NOT NULL CHECK (char_length(btrim(display_name)) BETWEEN 1 AND 120),
    email citext,
    role text NOT NULL DEFAULT 'editor' CHECK (role IN ('dono', 'editor', 'leitor')),
    version bigint NOT NULL DEFAULT 1,
    created_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    updated_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    deleted_at timestamptz
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_trip_members_trip_user
    ON app.trip_members (trip_id, user_id)
    WHERE user_id IS NOT NULL AND deleted_at IS NULL;

CREATE INDEX IF NOT EXISTS idx_trip_members_user_trip
    ON app.trip_members (user_id, trip_id)
    WHERE deleted_at IS NULL;

CREATE INDEX IF NOT EXISTS idx_trip_members_trip_id
    ON app.trip_members (trip_id)
    WHERE deleted_at IS NULL;

CREATE TRIGGER trg_trip_members_touch
    BEFORE UPDATE ON app.trip_members
    FOR EACH ROW
    EXECUTE FUNCTION app.fn_touch_updated_at_and_version();

CREATE TABLE IF NOT EXISTS app.trip_invites (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    trip_id uuid NOT NULL REFERENCES app.trips(id) ON DELETE CASCADE,
    invited_by_user_id uuid NOT NULL REFERENCES app.users(id) ON DELETE CASCADE,
    invite_token text NOT NULL UNIQUE,
    granted_role text NOT NULL DEFAULT 'editor' CHECK (granted_role IN ('editor', 'leitor')),
    max_uses integer NOT NULL DEFAULT 10 CHECK (max_uses >= 1),
    used_count integer NOT NULL DEFAULT 0 CHECK (used_count >= 0),
    expires_at timestamptz NOT NULL,
    revoked_at timestamptz,
    version bigint NOT NULL DEFAULT 1,
    created_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    updated_at timestamptz NOT NULL DEFAULT clock_timestamp()
);

CREATE INDEX IF NOT EXISTS idx_trip_invites_trip_id
    ON app.trip_invites (trip_id)
    WHERE revoked_at IS NULL;

CREATE TRIGGER trg_trip_invites_touch
    BEFORE UPDATE ON app.trip_invites
    FOR EACH ROW
    EXECUTE FUNCTION app.fn_touch_updated_at_and_version();
