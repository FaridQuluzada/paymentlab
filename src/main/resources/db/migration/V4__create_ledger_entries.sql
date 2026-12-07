create table ledger_entries (
    id             uuid           primary key,
    operation_id   uuid           not null,
    payment_id     uuid           not null references payments (id),
    merchant_id    uuid           not null references merchants (id),
    reference_type varchar(32)    not null,
    reference_id   uuid           not null,
    account        varchar(32)    not null,
    direction      varchar(8)     not null,
    amount         numeric(19, 2) not null,
    currency       varchar(3)     not null,
    created_at     timestamptz    not null,
    constraint ck_ledger_entries_amount_positive check (amount > 0),
    constraint ck_ledger_entries_direction check (direction in ('DEBIT', 'CREDIT')),
    constraint ck_ledger_entries_reference_type check (reference_type in ('PAYMENT_CAPTURE', 'REFUND')),
    constraint ck_ledger_entries_account check (account in ('CUSTOMER_FUNDS_CLEARING', 'MERCHANT_PAYABLE'))
);

create index idx_ledger_entries_payment_created_at on ledger_entries (payment_id, created_at);
create index idx_ledger_entries_operation on ledger_entries (operation_id);

create function reject_ledger_entry_change() returns trigger as $$
begin
    raise exception 'ledger_entries is append-only: % is not allowed', tg_op;
end;
$$ language plpgsql;

create trigger trg_ledger_entries_append_only
    before update or delete on ledger_entries
    for each row execute function reject_ledger_entry_change();
