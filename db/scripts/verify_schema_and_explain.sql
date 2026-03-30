SET search_path TO app, public;

SELECT table_name
FROM information_schema.tables
WHERE table_schema = 'app'
ORDER BY table_name;

EXPLAIN (ANALYZE, BUFFERS)
SELECT t.id, t.title, t.destination_summary, t.start_date, t.end_date, t.total_budget, t.status
FROM app.trips t
JOIN app.trip_members tm ON tm.trip_id = t.id
WHERE tm.user_id = '11111111-1111-4111-8111-111111111111'
  AND tm.deleted_at IS NULL
  AND t.deleted_at IS NULL
ORDER BY t.start_date ASC;

EXPLAIN (ANALYZE, BUFFERS)
SELECT d.day_number, d.trip_date, d.title AS day_title,
       a.id AS activity_id, a.title AS activity_title, a.start_time, a.sort_order
FROM app.itinerary_days d
LEFT JOIN app.activities a ON a.day_id = d.id AND a.deleted_at IS NULL
WHERE d.trip_id = 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa'
  AND d.deleted_at IS NULL
ORDER BY d.day_number ASC, a.sort_order ASC, a.start_time ASC;

EXPLAIN (ANALYZE, BUFFERS)
SELECT id, name, category,
       round(ST_Distance(coords, ST_SetSRID(ST_MakePoint(-9.2050, 38.6970), 4326)::geography)::numeric, 1) AS distance_meters
FROM app.saved_places
WHERE deleted_at IS NULL
  AND ST_DWithin(coords, ST_SetSRID(ST_MakePoint(-9.2050, 38.6970), 4326)::geography, 3000)
ORDER BY distance_meters ASC;

EXPLAIN (ANALYZE, BUFFERS)
SELECT member_id, display_name, total_paid_for_group_brl, total_share_owed_brl, net_balance_brl
FROM app.vw_trip_member_net_balances
WHERE trip_id = 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa';

EXPLAIN (ANALYZE, BUFFERS)
SELECT change_id, trip_id, entity_type, entity_id, operation, entity_version, payload, changed_at
FROM app.sync_changes
WHERE trip_id = 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa'
  AND change_id > 0
ORDER BY change_id ASC
LIMIT 100;
