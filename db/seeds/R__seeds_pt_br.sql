SET search_path TO app, public;

INSERT INTO app.currency_rates (currency, currency_name_pt_br, symbol, rate_to_brl, fetched_date)
VALUES
    ('BRL', 'Real Brasileiro', 'R$', 1.000000, CURRENT_DATE),
    ('USD', 'Dólar Americano', 'US$', 5.820000, CURRENT_DATE),
    ('EUR', 'Euro', '€', 6.180000, CURRENT_DATE),
    ('GBP', 'Libra Esterlina', '£', 7.390000, CURRENT_DATE),
    ('ARS', 'Peso Argentino', 'ARS', 0.005800, CURRENT_DATE),
    ('CLP', 'Peso Chileno', 'CLP', 0.006100, CURRENT_DATE)
ON CONFLICT (currency) DO UPDATE
SET rate_to_brl = EXCLUDED.rate_to_brl,
    fetched_date = EXCLUDED.fetched_date,
    updated_at = clock_timestamp();

INSERT INTO app.users (id, email, full_name, preferred_currency, locale)
VALUES
    ('11111111-1111-4111-8111-111111111111', 'marina@destinai.com.br', 'Marina Oliveira', 'BRL', 'pt-BR'),
    ('22222222-2222-4222-8222-222222222222', 'rafael@destinai.com.br', 'Rafael Costa', 'BRL', 'pt-BR')
ON CONFLICT (id) DO NOTHING;

INSERT INTO app.consents (id, user_id, policy_version, purpose, granted, ip_truncated)
VALUES
    ('c1111111-1111-4111-8111-111111111111', '11111111-1111-4111-8111-111111111111', '2026.1', 'privacidade_lgpd', true, '177.45.0.0/16')
ON CONFLICT (id) DO NOTHING;

INSERT INTO app.trips (id, owner_id, title, destination_summary, start_date, end_date, traveler_count, total_budget, currency, status, tags)
VALUES
    ('aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', '11111111-1111-4111-8111-111111111111', 'Lisboa', 'Lisboa, Portugal', '2027-03-12', '2027-03-19', 2, 8000.00, 'BRL', 'planejada', ARRAY['cultura', 'internacional', 'gastronomia']),
    ('bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb', '11111111-1111-4111-8111-111111111111', 'Florianópolis', 'Florianópolis, SC', '2027-01-03', '2027-01-10', 4, 4500.00, 'BRL', 'planejada', ARRAY['praia', 'familia']),
    ('cccccccc-cccc-4ccc-8ccc-cccccccccccc', '11111111-1111-4111-8111-111111111111', 'Gramado', 'Gramado, RS', '2027-07-18', '2027-07-22', 2, 3800.00, 'BRL', 'rascunho', ARRAY['frio', 'casal'])
ON CONFLICT (id) DO NOTHING;

INSERT INTO app.trip_members (id, trip_id, user_id, display_name, email, role)
VALUES
    ('33333333-3333-4333-8333-333333333331', 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', '11111111-1111-4111-8111-111111111111', 'Marina', 'marina@destinai.com.br', 'dono'),
    ('33333333-3333-4333-8333-333333333332', 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', '22222222-2222-4222-8222-222222222222', 'Rafael', 'rafael@destinai.com.br', 'editor'),
    ('33333333-3333-4333-8333-333333333333', 'bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb', '11111111-1111-4111-8111-111111111111', 'Marina', 'marina@destinai.com.br', 'dono'),
    ('33333333-3333-4333-8333-333333333334', 'cccccccc-cccc-4ccc-8ccc-cccccccccccc', '11111111-1111-4111-8111-111111111111', 'Marina', 'marina@destinai.com.br', 'dono')
ON CONFLICT (id) DO NOTHING;

INSERT INTO app.destinations (id, trip_id, city_name, state_or_country, coords, place_id, sort_order)
VALUES
    ('d1111111-1111-4111-8111-111111111111', 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 'Lisboa', 'Portugal', ST_SetSRID(ST_MakePoint(-9.1393, 38.7223), 4326)::geography, 'ChIJO_PkYRozGQ0R0DaQ5L3rAAQ', 1)
ON CONFLICT (id) DO NOTHING;

INSERT INTO app.itinerary_days (id, trip_id, day_number, trip_date, title)
VALUES
    ('44444444-4444-4444-8444-444444444441', 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 1, '2027-03-12', 'Belém'),
    ('44444444-4444-4444-8444-444444444442', 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 2, '2027-03-13', 'Alfama e Baixa'),
    ('44444444-4444-4444-8444-444444444443', 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 3, '2027-03-14', 'Sintra'),
    ('44444444-4444-4444-8444-444444444444', 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 4, '2027-03-15', 'Chiado e Bairro Alto')
ON CONFLICT (id) DO NOTHING;

INSERT INTO app.activities (id, trip_id, day_id, title, location_name, notes, category, start_time, duration_minutes, sort_order, coords, place_id, estimated_cost)
VALUES
    ('55555555-5555-4555-8555-555555555551', 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', '44444444-4444-4444-8444-444444444441', 'Mosteiro dos Jerónimos', 'Belém', 'Ingresso antecipado', 'passeio', '09:00', 120, 1, ST_SetSRID(ST_MakePoint(-9.2067, 38.6979), 4326)::geography, 'place_jeronimos', 120.00),
    ('55555555-5555-4555-8555-555555555552', 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', '44444444-4444-4444-8444-444444444441', 'Almoço em Belém', 'Pastéis e peixe grelhado', 'Pastéis de Belém', 'alimentacao', '12:30', 60, 2, ST_SetSRID(ST_MakePoint(-9.2032, 38.6975), 4326)::geography, 'place_pasteis_belem', 180.00),
    ('55555555-5555-4555-8555-555555555553', 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', '44444444-4444-4444-8444-444444444441', 'Torre de Belém', 'Belém', 'Pôr do sol no Tejo', 'passeio', '15:00', 90, 3, ST_SetSRID(ST_MakePoint(-9.2160, 38.6916), 4326)::geography, 'place_torre_belem', 90.00)
ON CONFLICT (id) DO NOTHING;

INSERT INTO app.saved_places (id, user_id, name, address, category, coords, place_id)
VALUES
    ('66666666-6666-4666-8666-666666666661', '11111111-1111-4111-8111-111111111111', 'Mosteiro dos Jerónimos', 'Praça do Império, Belém, Lisboa', 'passeio', ST_SetSRID(ST_MakePoint(-9.2067, 38.6979), 4326)::geography, 'place_jeronimos'),
    ('66666666-6666-4666-8666-666666666662', '11111111-1111-4111-8111-111111111111', 'Pastéis de Belém', 'Rua de Belém 84-92, Lisboa', 'alimentacao', ST_SetSRID(ST_MakePoint(-9.2032, 38.6975), 4326)::geography, 'place_pasteis_belem'),
    ('66666666-6666-4666-8666-666666666663', '11111111-1111-4111-8111-111111111111', 'Torre de Belém', 'Av. Brasília, Belém, Lisboa', 'passeio', ST_SetSRID(ST_MakePoint(-9.2160, 38.6916), 4326)::geography, 'place_torre_belem')
ON CONFLICT (id) DO NOTHING;

INSERT INTO app.expenses (id, trip_id, paid_by_member_id, title, category, amount, currency, exchange_rate_to_brl, incurred_date)
VALUES
    ('77777777-7777-4777-8777-777777777771', 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', '33333333-3333-4333-8333-333333333331', 'Passagens aéreas São Paulo - Lisboa', 'transporte', 2400.00, 'BRL', 1.000000, '2026-11-15'),
    ('77777777-7777-4777-8777-777777777772', 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', '33333333-3333-4333-8333-333333333332', 'Hotel Baixa Chiado (7 noites)', 'hospedagem', 1900.00, 'BRL', 1.000000, '2026-11-18'),
    ('77777777-7777-4777-8777-777777777773', 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', '33333333-3333-4333-8333-333333333331', 'Restaurantes em Belém e Chiado', 'alimentacao', 620.00, 'BRL', 1.000000, '2026-11-20'),
    ('77777777-7777-4777-8777-777777777774', 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', '33333333-3333-4333-8333-333333333332', 'Ingressos museus e Lisboa Card', 'passeios', 400.00, 'BRL', 1.000000, '2026-11-22')
ON CONFLICT (id) DO NOTHING;

INSERT INTO app.expense_splits (id, expense_id, member_id, share_amount_brl, is_settled)
VALUES
    ('88888888-8888-4888-8888-888888888881', '77777777-7777-4777-8777-777777777771', '33333333-3333-4333-8333-333333333331', 1200.00, false),
    ('88888888-8888-4888-8888-888888888882', '77777777-7777-4777-8777-777777777771', '33333333-3333-4333-8333-333333333332', 1200.00, false),
    ('88888888-8888-4888-8888-888888888883', '77777777-7777-4777-8777-777777777772', '33333333-3333-4333-8333-333333333331', 950.00, false),
    ('88888888-8888-4888-8888-888888888884', '77777777-7777-4777-8777-777777777772', '33333333-3333-4333-8333-333333333332', 950.00, false),
    ('88888888-8888-4888-8888-888888888885', '77777777-7777-4777-8777-777777777773', '33333333-3333-4333-8333-333333333331', 310.00, false),
    ('88888888-8888-4888-8888-888888888886', '77777777-7777-4777-8777-777777777773', '33333333-3333-4333-8333-333333333332', 310.00, false),
    ('88888888-8888-4888-8888-888888888887', '77777777-7777-4777-8777-777777777774', '33333333-3333-4333-8333-333333333331', 200.00, false),
    ('88888888-8888-4888-8888-888888888888', '77777777-7777-4777-8777-777777777774', '33333333-3333-4333-8333-333333333332', 200.00, false)
ON CONFLICT (id) DO NOTHING;

INSERT INTO app.bookings (id, trip_id, booking_type, provider_name, confirmation_ciphertext, starts_at, ends_at, price_amount, currency, notes)
VALUES
    ('99999999-9999-4999-8999-999999999991', 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 'voo', 'TAP Air Portugal · TP082', 'ENC:AES256:TAP-9X4K2B', '2027-03-12 15:30:00+00', '2027-03-13 05:15:00+00', 2400.00, 'BRL', 'Assentos 14A e 14B'),
    ('99999999-9999-4999-8999-999999999992', 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 'hospedagem', 'Hotel Baixa Chiado Boutique', 'ENC:AES256:HTL-778291-PT', '2027-03-13 15:00:00+00', '2027-03-19 11:00:00+00', 1900.00, 'BRL', 'Café da manhã incluso')
ON CONFLICT (id) DO NOTHING;

INSERT INTO app.checklist_items (id, trip_id, title, category, template_key, is_checked, sort_order)
VALUES
    ('a0000000-0000-4000-8000-000000000001', 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 'Passaporte válido (mínimo 6 meses)', 'Documentos', 'internacional', true, 1),
    ('a0000000-0000-4000-8000-000000000002', 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 'Seguro viagem Europa (Espaço Schengen)', 'Documentos', 'internacional', true, 2),
    ('a0000000-0000-4000-8000-000000000003', 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 'Adaptador de tomada europeu Tipo C/F', 'Eletrônicos', 'internacional', true, 3),
    ('a0000000-0000-4000-8000-000000000004', 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 'Euros em espécie para pequenas despesas', 'Finanças', 'internacional', false, 4)
ON CONFLICT (id) DO NOTHING;

INSERT INTO app.reminders (id, trip_id, user_id, title, reminder_type, trigger_at, is_completed)
VALUES
    ('b0000000-0000-4000-8000-000000000001', 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', '11111111-1111-4111-8111-111111111111', 'Fazer check-in online do voo TAP TP082', 'checkin_online', '2027-03-10 15:30:00+00', false)
ON CONFLICT (id) DO NOTHING;

INSERT INTO app.sync_changes (trip_id, entity_type, entity_id, operation, entity_version, changed_by_user_id, payload)
VALUES
    ('aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 'trip', 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 'UPSERT', 1, '11111111-1111-4111-8111-111111111111', '{"title":"Lisboa","status":"planejada"}'::jsonb);
