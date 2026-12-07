insert into merchants (id, name, status, per_transaction_limit, daily_limit, min_transaction_amount,
                       description_required, partial_refunds_allowed, high_value_allowed, created_at, updated_at)
values ('11111111-1111-4111-8111-111111111111', 'Baku Electronics', 'ACTIVE',
        5000.00, 20000.00, 1.00, false, true, false,
        timestamptz '2025-01-01 00:00:00+00', timestamptz '2025-01-01 00:00:00+00'),
       ('22222222-2222-4222-8222-222222222222', 'Caspian Travel', 'ACTIVE',
        25000.00, 100000.00, 10.00, true, true, true,
        timestamptz '2025-01-01 00:00:00+00', timestamptz '2025-01-01 00:00:00+00'),
       ('33333333-3333-4333-8333-333333333333', 'Nizami Coffee', 'ACTIVE',
        200.00, 1500.00, 0.50, false, false, false,
        timestamptz '2025-01-01 00:00:00+00', timestamptz '2025-01-01 00:00:00+00'),
       ('44444444-4444-4444-8444-444444444444', 'Old Town Books', 'INACTIVE',
        1000.00, 5000.00, 1.00, false, true, false,
        timestamptz '2025-01-01 00:00:00+00', timestamptz '2025-01-01 00:00:00+00');

insert into merchant_currencies (merchant_id, currency)
values ('11111111-1111-4111-8111-111111111111', 'AZN'),
       ('11111111-1111-4111-8111-111111111111', 'USD'),
       ('22222222-2222-4222-8222-222222222222', 'AZN'),
       ('22222222-2222-4222-8222-222222222222', 'USD'),
       ('22222222-2222-4222-8222-222222222222', 'EUR'),
       ('33333333-3333-4333-8333-333333333333', 'AZN'),
       ('44444444-4444-4444-8444-444444444444', 'AZN');
