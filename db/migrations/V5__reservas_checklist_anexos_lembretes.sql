SET search_path TO app, public;

CREATE TABLE IF NOT EXISTS app.attachments (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    trip_id uuid NOT NULL REFERENCES app.trips(id) ON DELETE CASCADE,
    uploaded_by_user_id uuid REFERENCES app.users(id) ON DELETE SET NULL,
    file_name text NOT NULL CHECK (char_length(btrim(file_name)) BETWEEN 1 AND 255),
    mime_type text NOT NULL CHECK (mime_type IN ('application/pdf', 'image/jpeg', 'image/png', 'image/webp')),
    storage_object_key text NOT NULL UNIQUE,
    size_bytes bigint NOT NULL CHECK (size_bytes BETWEEN 1 AND 26214400),
    sha256_checksum text NOT NULL,
    is_sensitive_encrypted boolean NOT NULL DEFAULT false,
    version bigint NOT NULL DEFAULT 1,
    created_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    updated_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    deleted_at timestamptz
);

CREATE INDEX IF NOT EXISTS idx_attachments_trip_id
    ON app.attachments (trip_id)
    WHERE deleted_at IS NULL;

CREATE TRIGGER trg_attachments_touch
    BEFORE UPDATE ON app.attachments
    FOR EACH ROW
    EXECUTE FUNCTION app.fn_touch_updated_at_and_version();

CREATE TABLE IF NOT EXISTS app.bookings (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    trip_id uuid NOT NULL REFERENCES app.trips(id) ON DELETE CASCADE,
    booking_type text NOT NULL CHECK (
        booking_type IN ('voo', 'hospedagem', 'locacao_veiculo', 'transporte', 'passeio', 'seguro')
    ),
    provider_name text NOT NULL CHECK (char_length(btrim(provider_name)) BETWEEN 1 AND 180),
    confirmation_ciphertext text NOT NULL,
    starts_at timestamptz NOT NULL,
    ends_at timestamptz,
    price_amount numeric(14, 2) NOT NULL DEFAULT 0.00 CHECK (price_amount >= 0),
    currency char(3) NOT NULL DEFAULT 'BRL' CHECK (currency ~ '^[A-Z]{3}$'),
    attachment_id uuid REFERENCES app.attachments(id) ON DELETE SET NULL,
    notes text NOT NULL DEFAULT '',
    version bigint NOT NULL DEFAULT 1,
    created_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    updated_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    deleted_at timestamptz
);

CREATE INDEX IF NOT EXISTS idx_bookings_trip_starts_at
    ON app.bookings (trip_id, starts_at ASC)
    WHERE deleted_at IS NULL;

CREATE INDEX IF NOT EXISTS idx_bookings_attachment_id
    ON app.bookings (attachment_id)
    WHERE attachment_id IS NOT NULL AND deleted_at IS NULL;

CREATE TRIGGER trg_bookings_touch
    BEFORE UPDATE ON app.bookings
    FOR EACH ROW
    EXECUTE FUNCTION app.fn_touch_updated_at_and_version();

CREATE TABLE IF NOT EXISTS app.checklist_items (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    trip_id uuid NOT NULL REFERENCES app.trips(id) ON DELETE CASCADE,
    title text NOT NULL CHECK (char_length(btrim(title)) BETWEEN 1 AND 180),
    category text NOT NULL DEFAULT 'Bagagem' CHECK (
        category IN ('Documentos', 'Roupas', 'Saúde', 'Eletrônicos', 'Acessórios', 'Finanças', 'Bagagem')
    ),
    template_key text CHECK (
        template_key IS NULL OR template_key IN ('praia', 'frio', 'internacional', 'mochilao', 'personalizado')
    ),
    is_checked boolean NOT NULL DEFAULT false,
    sort_order integer NOT NULL DEFAULT 1 CHECK (sort_order >= 1),
    version bigint NOT NULL DEFAULT 1,
    created_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    updated_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    deleted_at timestamptz
);

CREATE INDEX IF NOT EXISTS idx_checklist_items_trip_sort
    ON app.checklist_items (trip_id, sort_order ASC)
    WHERE deleted_at IS NULL;

CREATE INDEX IF NOT EXISTS idx_checklist_items_trip_checked
    ON app.checklist_items (trip_id, is_checked)
    WHERE deleted_at IS NULL;

CREATE TRIGGER trg_checklist_items_touch
    BEFORE UPDATE ON app.checklist_items
    FOR EACH ROW
    EXECUTE FUNCTION app.fn_touch_updated_at_and_version();

CREATE TABLE IF NOT EXISTS app.reminders (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    trip_id uuid NOT NULL REFERENCES app.trips(id) ON DELETE CASCADE,
    user_id uuid REFERENCES app.users(id) ON DELETE CASCADE,
    title text NOT NULL CHECK (char_length(btrim(title)) BETWEEN 1 AND 200),
    reminder_type text NOT NULL CHECK (
        reminder_type IN ('viagem_iminente', 'checkin_online', 'passaporte_visto', 'medicamentos', 'personalizado')
    ),
    trigger_at timestamptz NOT NULL,
    is_completed boolean NOT NULL DEFAULT false,
    notified_at timestamptz,
    version bigint NOT NULL DEFAULT 1,
    created_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    updated_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    deleted_at timestamptz
);

CREATE INDEX IF NOT EXISTS idx_reminders_trip_trigger
    ON app.reminders (trip_id, trigger_at ASC)
    WHERE deleted_at IS NULL;

CREATE INDEX IF NOT EXISTS idx_reminders_pending_trigger
    ON app.reminders (trigger_at ASC)
    WHERE is_completed = false AND notified_at IS NULL AND deleted_at IS NULL;

CREATE TRIGGER trg_reminders_touch
    BEFORE UPDATE ON app.reminders
    FOR EACH ROW
    EXECUTE FUNCTION app.fn_touch_updated_at_and_version();
