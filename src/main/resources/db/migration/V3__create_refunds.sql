create table refunds (
    id         uuid           primary key,
    payment_id uuid           not null references payments (id),
    amount     numeric(19, 2) not null,
    currency   varchar(3)     not null,
    type       varchar(16)    not null,
    reason     varchar(255),
    created_at timestamptz    not null,
    constraint ck_refunds_amount_positive check (amount > 0),
    constraint ck_refunds_type check (type in ('FULL', 'PARTIAL'))
);

create index idx_refunds_payment_created_at on refunds (payment_id, created_at);
