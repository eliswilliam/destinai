SET search_path TO app, public;

CREATE TABLE IF NOT EXISTS app.currency_rates (
    currency char(3) PRIMARY KEY CHECK (currency ~ '^[A-Z]{3}$'),
    currency_name_pt_br text NOT NULL,
    symbol text NOT NULL,
    rate_to_brl numeric(14, 6) NOT NULL CHECK (rate_to_brl > 0),
    fetched_date date NOT NULL DEFAULT CURRENT_DATE,
    updated_at timestamptz NOT NULL DEFAULT clock_timestamp()
);

CREATE TABLE IF NOT EXISTS app.expenses (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    trip_id uuid NOT NULL REFERENCES app.trips(id) ON DELETE CASCADE,
    paid_by_member_id uuid NOT NULL REFERENCES app.trip_members(id) ON DELETE RESTRICT,
    title text NOT NULL CHECK (char_length(btrim(title)) BETWEEN 1 AND 180),
    category text NOT NULL CHECK (
        category IN ('transporte', 'hospedagem', 'alimentacao', 'passeios', 'compras', 'outros')
    ),
    amount numeric(14, 2) NOT NULL CHECK (amount > 0),
    currency char(3) NOT NULL DEFAULT 'BRL' CHECK (currency ~ '^[A-Z]{3}$'),
    exchange_rate_to_brl numeric(14, 6) NOT NULL DEFAULT 1.000000 CHECK (exchange_rate_to_brl > 0),
    amount_brl numeric(14, 2) GENERATED ALWAYS AS (round(amount * exchange_rate_to_brl, 2)) STORED,
    incurred_date date NOT NULL DEFAULT CURRENT_DATE,
    notes text NOT NULL DEFAULT '',
    version bigint NOT NULL DEFAULT 1,
    created_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    updated_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    deleted_at timestamptz
);

CREATE INDEX IF NOT EXISTS idx_expenses_trip_date
    ON app.expenses (trip_id, incurred_date DESC)
    WHERE deleted_at IS NULL;

CREATE INDEX IF NOT EXISTS idx_expenses_trip_category
    ON app.expenses (trip_id, category)
    WHERE deleted_at IS NULL;

CREATE INDEX IF NOT EXISTS idx_expenses_paid_by_member
    ON app.expenses (paid_by_member_id)
    WHERE deleted_at IS NULL;

CREATE TRIGGER trg_expenses_touch
    BEFORE UPDATE ON app.expenses
    FOR EACH ROW
    EXECUTE FUNCTION app.fn_touch_updated_at_and_version();

CREATE TABLE IF NOT EXISTS app.expense_splits (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    expense_id uuid NOT NULL REFERENCES app.expenses(id) ON DELETE CASCADE,
    member_id uuid NOT NULL REFERENCES app.trip_members(id) ON DELETE RESTRICT,
    share_amount_brl numeric(14, 2) NOT NULL CHECK (share_amount_brl >= 0),
    is_settled boolean NOT NULL DEFAULT false,
    settled_at timestamptz,
    version bigint NOT NULL DEFAULT 1,
    created_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    updated_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    deleted_at timestamptz
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_expense_splits_expense_member
    ON app.expense_splits (expense_id, member_id)
    WHERE deleted_at IS NULL;

CREATE INDEX IF NOT EXISTS idx_expense_splits_member_unsettled
    ON app.expense_splits (member_id, is_settled)
    WHERE deleted_at IS NULL;

CREATE TRIGGER trg_expense_splits_touch
    BEFORE UPDATE ON app.expense_splits
    FOR EACH ROW
    EXECUTE FUNCTION app.fn_touch_updated_at_and_version();

CREATE OR REPLACE VIEW app.vw_trip_member_net_balances AS
WITH credits AS (
    SELECT
        e.trip_id,
        e.paid_by_member_id AS member_id,
        SUM(es.share_amount_brl) AS total_credited_brl
    FROM app.expenses e
    JOIN app.expense_splits es ON es.expense_id = e.id
    WHERE e.deleted_at IS NULL
      AND es.deleted_at IS NULL
      AND es.is_settled = false
    GROUP BY e.trip_id, e.paid_by_member_id
),
debits AS (
    SELECT
        e.trip_id,
        es.member_id,
        SUM(es.share_amount_brl) AS total_debited_brl
    FROM app.expenses e
    JOIN app.expense_splits es ON es.expense_id = e.id
    WHERE e.deleted_at IS NULL
      AND es.deleted_at IS NULL
      AND es.is_settled = false
    GROUP BY e.trip_id, es.member_id
)
SELECT
    tm.trip_id,
    tm.id AS member_id,
    tm.display_name,
    COALESCE(c.total_credited_brl, 0.00) AS total_paid_for_group_brl,
    COALESCE(d.total_debited_brl, 0.00) AS total_share_owed_brl,
    COALESCE(c.total_credited_brl, 0.00) - COALESCE(d.total_debited_brl, 0.00) AS net_balance_brl
FROM app.trip_members tm
LEFT JOIN credits c ON c.trip_id = tm.trip_id AND c.member_id = tm.id
LEFT JOIN debits d ON d.trip_id = tm.trip_id AND d.member_id = tm.id
WHERE tm.deleted_at IS NULL;
