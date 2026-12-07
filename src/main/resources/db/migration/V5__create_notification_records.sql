create table notification_records (
    id              uuid         primary key,
    event_id        uuid         not null,
    event_type      varchar(32)  not null,
    payment_id      uuid         not null,
    merchant_id     uuid         not null,
    message         varchar(255) not null,
    event_timestamp timestamptz  not null,
    recorded_at     timestamptz  not null
);

create index idx_notification_records_payment on notification_records (payment_id, event_timestamp);
