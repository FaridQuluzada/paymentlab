create table merchants (
    id                      uuid           primary key,
    name                    varchar(120)   not null,
    status                  varchar(16)    not null,
    per_transaction_limit   numeric(19, 2) not null,
    daily_limit             numeric(19, 2) not null,
    min_transaction_amount  numeric(19, 2) not null default 0,
    description_required    boolean        not null default false,
    partial_refunds_allowed boolean        not null default true,
    high_value_allowed      boolean        not null default false,
    created_at              timestamptz    not null,
    updated_at              timestamptz    not null,
    constraint ck_merchants_status check (status in ('ACTIVE', 'INACTIVE')),
    constraint ck_merchants_limits_positive check (per_transaction_limit > 0 and daily_limit > 0),
    constraint ck_merchants_limits_order check (per_transaction_limit <= daily_limit),
    constraint ck_merchants_min_amount check (
        min_transaction_amount >= 0 and min_transaction_amount <= per_transaction_limit)
);

create unique index uq_merchants_name on merchants (lower(name));

create table merchant_currencies (
    merchant_id uuid       not null references merchants (id),
    currency    varchar(3) not null,
    primary key (merchant_id, currency),
    constraint ck_merchant_currencies_code check (currency ~ '^[A-Z]{3}$')
);
