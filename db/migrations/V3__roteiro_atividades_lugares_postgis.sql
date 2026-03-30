SET search_path TO app, public;

CREATE TABLE IF NOT EXISTS app.destinations (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    trip_id uuid NOT NULL REFERENCES app.trips(id) ON DELETE CASCADE,
    city_name text NOT NULL CHECK (char_length(btrim(city_name)) BETWEEN 1 AND 120),
    state_or_country text NOT NULL CHECK (char_length(btrim(state_or_country)) BETWEEN 1 AND 120),
    coords geography(Point, 4326) NOT NULL,
    latitude double precision GENERATED ALWAYS AS (ST_Y(coords::geometry)) STORED,
    longitude double precision GENERATED ALWAYS AS (ST_X(coords::geometry)) STORED,
    place_id text,
    sort_order integer NOT NULL DEFAULT 1 CHECK (sort_order >= 1),
    version bigint NOT NULL DEFAULT 1,
    created_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    updated_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    deleted_at timestamptz
);

CREATE INDEX IF NOT EXISTS idx_destinations_trip_order
    ON app.destinations (trip_id, sort_order ASC)
    WHERE deleted_at IS NULL;

CREATE INDEX IF NOT EXISTS idx_destinations_coords_gist
    ON app.destinations USING GIST (coords)
    WHERE deleted_at IS NULL;

CREATE TRIGGER trg_destinations_touch
    BEFORE UPDATE ON app.destinations
    FOR EACH ROW
    EXECUTE FUNCTION app.fn_touch_updated_at_and_version();

CREATE TABLE IF NOT EXISTS app.itinerary_days (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    trip_id uuid NOT NULL REFERENCES app.trips(id) ON DELETE CASCADE,
    day_number integer NOT NULL CHECK (day_number BETWEEN 1 AND 365),
    trip_date date NOT NULL,
    title text NOT NULL CHECK (char_length(btrim(title)) BETWEEN 1 AND 140),
    notes text NOT NULL DEFAULT '',
    version bigint NOT NULL DEFAULT 1,
    created_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    updated_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    deleted_at timestamptz
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_itinerary_days_trip_day_number
    ON app.itinerary_days (trip_id, day_number)
    WHERE deleted_at IS NULL;

CREATE INDEX IF NOT EXISTS idx_itinerary_days_trip_date
    ON app.itinerary_days (trip_id, trip_date ASC)
    WHERE deleted_at IS NULL;

CREATE TRIGGER trg_itinerary_days_touch
    BEFORE UPDATE ON app.itinerary_days
    FOR EACH ROW
    EXECUTE FUNCTION app.fn_touch_updated_at_and_version();

CREATE TABLE IF NOT EXISTS app.activities (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    trip_id uuid NOT NULL REFERENCES app.trips(id) ON DELETE CASCADE,
    day_id uuid NOT NULL REFERENCES app.itinerary_days(id) ON DELETE CASCADE,
    title text NOT NULL CHECK (char_length(btrim(title)) BETWEEN 1 AND 160),
    location_name text NOT NULL DEFAULT '',
    notes text NOT NULL DEFAULT '',
    category text NOT NULL DEFAULT 'passeio' CHECK (
        category IN ('passeio', 'alimentacao', 'transporte', 'hospedagem', 'compras', 'outros')
    ),
    start_time time NOT NULL,
    duration_minutes integer NOT NULL DEFAULT 60 CHECK (duration_minutes BETWEEN 5 AND 1440),
    sort_order integer NOT NULL DEFAULT 1 CHECK (sort_order >= 1),
    coords geography(Point, 4326),
    latitude double precision GENERATED ALWAYS AS (
        CASE WHEN coords IS NOT NULL THEN ST_Y(coords::geometry) ELSE NULL END
    ) STORED,
    longitude double precision GENERATED ALWAYS AS (
        CASE WHEN coords IS NOT NULL THEN ST_X(coords::geometry) ELSE NULL END
    ) STORED,
    place_id text,
    estimated_cost numeric(14, 2) NOT NULL DEFAULT 0.00 CHECK (estimated_cost >= 0),
    currency char(3) NOT NULL DEFAULT 'BRL' CHECK (currency ~ '^[A-Z]{3}$'),
    version bigint NOT NULL DEFAULT 1,
    created_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    updated_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    deleted_at timestamptz
);

CREATE INDEX IF NOT EXISTS idx_activities_day_sort_time
    ON app.activities (day_id, sort_order ASC, start_time ASC)
    WHERE deleted_at IS NULL;

CREATE INDEX IF NOT EXISTS idx_activities_trip_id
    ON app.activities (trip_id)
    WHERE deleted_at IS NULL;

CREATE INDEX IF NOT EXISTS idx_activities_coords_gist
    ON app.activities USING GIST (coords)
    WHERE coords IS NOT NULL AND deleted_at IS NULL;

CREATE TRIGGER trg_activities_touch
    BEFORE UPDATE ON app.activities
    FOR EACH ROW
    EXECUTE FUNCTION app.fn_touch_updated_at_and_version();

CREATE TABLE IF NOT EXISTS app.saved_places (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id uuid NOT NULL REFERENCES app.users(id) ON DELETE CASCADE,
    name text NOT NULL CHECK (char_length(btrim(name)) BETWEEN 1 AND 200),
    address text NOT NULL DEFAULT '',
    category text NOT NULL DEFAULT 'passeio' CHECK (
        category IN ('passeio', 'alimentacao', 'transporte', 'hospedagem', 'compras', 'outros')
    ),
    coords geography(Point, 4326) NOT NULL,
    latitude double precision GENERATED ALWAYS AS (ST_Y(coords::geometry)) STORED,
    longitude double precision GENERATED ALWAYS AS (ST_X(coords::geometry)) STORED,
    place_id text NOT NULL,
    version bigint NOT NULL DEFAULT 1,
    created_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    updated_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    deleted_at timestamptz
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_saved_places_user_place_id
    ON app.saved_places (user_id, place_id)
    WHERE deleted_at IS NULL;

CREATE INDEX IF NOT EXISTS idx_saved_places_coords_gist
    ON app.saved_places USING GIST (coords)
    WHERE deleted_at IS NULL;

CREATE INDEX IF NOT EXISTS idx_saved_places_name_trgm
    ON app.saved_places USING GIN (name gin_trgm_ops)
    WHERE deleted_at IS NULL;

CREATE TRIGGER trg_saved_places_touch
    BEFORE UPDATE ON app.saved_places
    FOR EACH ROW
    EXECUTE FUNCTION app.fn_touch_updated_at_and_version();
