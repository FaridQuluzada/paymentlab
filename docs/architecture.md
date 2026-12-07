# Architecture overview

PaymentLab is a modular monolith: one Spring Boot application, one PostgreSQL database, one Kafka topic.
The code is organised by feature under `com.paymentlab`, and each business module has the same internal
layout:

| Package       | Contents                                                       |
|---------------|----------------------------------------------------------------|
| `api`         | REST controller, request and response DTOs, request validation |
| `application` | application services and policies, transaction boundaries      |
| `domain`      | JPA entities, value objects, enums, repositories               |

Some modules have an extra package for a specific concern: `payment.provider` (provider simulator),
`risk.rule` (rule implementations) and `notification.event` (event envelope, Kafka publisher and consumer).

## Runtime view

```mermaid
flowchart LR
    client([API client]) -->|REST / JSON| app[PaymentLab<br/>Spring Boot application]
    app -->|JPA, Flyway| db[(PostgreSQL)]
    app -->|publish payment events| kafka[[Kafka<br/>paymentlab.payment-events]]
    kafka -->|consume| app
```

## Module dependencies

```mermaid
flowchart TD
    refund --> payment
    refund --> merchant
    refund --> ledger
    refund --> notification
    payment --> merchant
    payment --> risk
    payment --> ledger
    payment --> notification
    risk --> merchant
    risk --> configuration
    notification --> configuration
    payment --> configuration
    merchant --> common
    risk --> common
    payment --> common
    refund --> common
```

| Module          | Responsibility                                                               | Depends on                                                              |
|-----------------|------------------------------------------------------------------------------|-------------------------------------------------------------------------|
| `merchant`      | Merchant registration, status, supported currencies, limits, merchant rules  | `common`                                                                |
| `risk`          | Risk rules evaluated before a payment is authorized                          | `merchant`, `configuration`, `common`                                   |
| `ledger`        | Balanced, append-only debit and credit entries                               | none                                                                    |
| `notification`  | Event envelope, Kafka publishing and consumption, notification records       | `configuration`                                                         |
| `payment`       | Authorization, capture, cancellation, retrieval, history, provider simulator | `merchant`, `risk`, `ledger`, `notification`, `configuration`, `common` |
| `refund`        | Full and partial refunds, refund history                                     | `payment`, `merchant`, `ledger`, `notification`, `common`               |
| `common`        | Error model and exception handler, money helpers, paging response            | none                                                                    |
| `configuration` | Typed application properties, clock, Kafka topic, OpenAPI metadata           | none                                                                    |

The dependency graph has no cycles. `risk` needs the merchant's daily payment volume, which is owned by
`payment`; `risk` therefore declares the `DailyVolumeProvider` interface and `payment` implements it
(`PaymentDailyVolumeAdapter`).

Modules reference each other's aggregates by identifier: `Payment`, `Refund`, `LedgerEntry` and
`NotificationRecord` store `merchantId` / `paymentId` as UUID columns, and referential integrity is
enforced by foreign keys in the database.

## Where the business rules live

| Rule                                                                  | Location                                           |
|-----------------------------------------------------------------------|----------------------------------------------------|
| Request shape (required fields, positive amounts, ISO currency)       | request DTOs in each module's `api` package        |
| Merchant limits consistency                                           | `merchant.domain.MerchantLimits`                   |
| Minimum amount, required description, full-refund-only merchants      | `merchant.application.MerchantPaymentPolicy`       |
| Inactive merchant, currency, transaction, daily and high-value limits | `risk.rule.*`, combined by `RiskAssessmentService` |
| Payment state transitions and refundable amount                       | `payment.domain.Payment`, `PaymentStatus`          |
| Provider approval or decline                                          | `payment.provider.SimulatedPaymentProvider`        |
| Refund type and orchestration                                         | `refund.application.RefundService`                 |
| Balanced postings, account selection                                  | `ledger.domain.LedgerPosting`                      |
| Ledger immutability                                                   | `@Immutable` entity and a database trigger         |

## Request flows

### Authorize

```mermaid
sequenceDiagram
    participant C as Client
    participant P as PaymentService
    participant M as MerchantService
    participant R as RiskAssessmentService
    participant MP as MerchantPaymentPolicy
    participant S as SimulatedPaymentProvider
    participant DB as PostgreSQL
    participant K as Kafka

    C->>P: POST /api/payments
    P->>M: get(merchantId)
    P->>R: assertAcceptable(merchant, amount, currency)
    P->>MP: validatePayment(merchant, amount, description)
    P->>S: authorize(amount)
    P->>DB: insert payment (AUTHORIZED or DECLINED)
    P-->>C: 201 payment
    P-)K: PAYMENT_AUTHORIZED / PAYMENT_DECLINED (after commit)
```

### Capture and refund

Capture and refund lock the payment row (`select ... for update`), change the payment state, and write the
refund and the ledger entries in the same transaction. `LedgerService` requires an existing transaction,
so ledger entries cannot be written outside the operation that causes them.

```mermaid
sequenceDiagram
    participant C as Client
    participant RF as RefundService
    participant P as PaymentService
    participant L as LedgerService
    participant DB as PostgreSQL
    participant K as Kafka

    C->>RF: POST /api/payments/{id}/refunds
    RF->>P: getForUpdate(paymentId)
    RF->>RF: check state, merchant refund rule, remaining amount
    RF->>DB: update payment, insert refund
    RF->>L: recordRefund(...)
    L->>DB: insert debit and credit entries
    RF-->>C: 201 refund
    RF-)K: PAYMENT_REFUNDED (after commit)
```

### Events

Services hand events to `PaymentEventPublisher`. `KafkaPaymentEventRelay` sends them to Kafka once the
surrounding database transaction has committed, so an event is never published for a rolled-back change.
`PaymentEventConsumer` reads the topic and `NotificationService` stores a notification record per event.

## Data model

```mermaid
erDiagram
    merchants ||--o{ merchant_currencies : supports
    merchants ||--o{ payments : owns
    payments ||--o{ refunds : has
    payments ||--o{ ledger_entries : produces
    merchants ||--o{ ledger_entries : "is party of"
    payments ||--o{ notification_records : "is described by"
```

The schema is created by Flyway (`db/migration`, versions 1 to 5); Hibernate only validates it
(`spring.jpa.hibernate.ddl-auto=validate`). Local seed data is a separate Flyway location (`db/seed`).
