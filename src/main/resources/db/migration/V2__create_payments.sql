create table payments (
    id                 uuid           primary key,
    merchant_id        uuid           not null references merchants (id),
    amount             numeric(19, 2) not null,
    currency           varchar(3)     not null,
    status             varchar(24)    not null,
    description        varchar(255),
    refunded_amount    numeric(19, 2) not null default 0,
    decline_code       varchar(64),
    provider_reference varchar(64),
    created_at         timestamptz    not null,
    updated_at         timestamptz    not null,
    captured_at        timestamptz,
    cancelled_at       timestamptz,
    version            bigint         not null default 0,
    constraint ck_payments_amount_positive check (amount > 0),
    constraint ck_payments_currency_code check (currency ~ '^[A-Z]{3}$'),
    constraint ck_payments_status check (
        status in ('AUTHORIZED', 'CAPTURED', 'PARTIALLY_REFUNDED', 'REFUNDED', 'CANCELLED', 'DECLINED')),
    constraint ck_payments_refunded_amount check (refunded_amount >= 0 and refunded_amount <= amount)
);

create index idx_payments_created_at on payments (created_at desc, id);
create index idx_payments_merchant_created_at on payments (merchant_id, created_at desc);
create index idx_payments_status_created_at on payments (status, created_at desc);
