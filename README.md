# PaymentLab

PaymentLab is a synthetic, educational payment processing backend. It models a merchant-facing payment
gateway as a modular monolith: merchants are onboarded with limits and rules, payments are authorized
against a simulated provider, captured, cancelled and refunded, every money movement is written to an
append-only ledger, and payment lifecycle events are published to Kafka and recorded as simulated
notifications.

It does not talk to real payment providers and must not be used with real cardholder or financial data.

## Technology

| Area          | Choice                                                             |
|---------------|--------------------------------------------------------------------|
| Language      | Java 21                                                            |
| Framework     | Spring Boot 3.5.16 (Web, Validation, Data JPA, Actuator, Kafka)    |
| Build         | Gradle 8.14.4 (wrapper included)                                   |
| Database      | PostgreSQL 17.6, schema managed by Flyway                          |
| Messaging     | Apache Kafka 3.9.1 (KRaft, single node)                            |
| API docs      | springdoc-openapi 2.8.17 (Swagger UI)                              |
| Tests         | JUnit 5, AssertJ, Awaitility, Testcontainers                       |

## Prerequisites

- JDK 21
- Docker with Docker Compose v2

## Run locally

```bash
docker compose up -d
./gradlew bootRun
```

`docker compose up -d` starts PostgreSQL on `localhost:5432` and Kafka on `localhost:9092`. Add `--wait`
to block until both containers are healthy. On startup the application applies the Flyway migrations and
the local seed data, then listens on `http://localhost:8080`.

| What                | Where                                          |
|---------------------|------------------------------------------------|
| Swagger UI          | http://localhost:8080/swagger-ui.html          |
| OpenAPI document    | http://localhost:8080/v3/api-docs              |
| Health              | http://localhost:8080/actuator/health          |
| Flyway status       | http://localhost:8080/actuator/flyway          |

### Try it

```bash
./scripts/demo.sh
```

The script walks through the main flows with `curl` (merchant registration, authorize, capture, partial
and full refund, ledger, notifications, cancellation, a provider decline, validation and risk errors,
transaction history) and stops if a response has an unexpected HTTP status.

The same requests are available for the IntelliJ IDEA HTTP client in [`http/paymentlab.http`](http/paymentlab.http);
select the `local` environment from `http/http-client.env.json`.

### Stop and reset

```bash
docker compose stop            # stop the containers, keep the data
docker compose down            # remove the containers, keep the data volumes
./scripts/reset-local.sh       # delete all local data and start again with empty volumes
```

`reset-local.sh` asks for confirmation before it deletes the PostgreSQL and Kafka volumes. Use `--yes`
to skip the prompt and `--down-only` to leave the infrastructure stopped afterwards.

## Configuration

The defaults work with the provided Compose file. To change them, copy `.env.example` to `.env`:

- Docker Compose reads `.env` automatically (`POSTGRES_*`, `KAFKA_PORT`).
- The application reads environment variables; export them before starting it:

  ```bash
  set -a; source .env; set +a
  ./gradlew bootRun
  ```

| Variable                               | Default                                        | Purpose                                    |
|----------------------------------------|------------------------------------------------|--------------------------------------------|
| `PAYMENTLAB_DB_URL`                    | `jdbc:postgresql://localhost:5432/paymentlab`  | JDBC URL                                   |
| `PAYMENTLAB_DB_USER`                   | `paymentlab`                                   | Database user                              |
| `PAYMENTLAB_DB_PASSWORD`               | `paymentlab_local`                             | Database password (local development only) |
| `PAYMENTLAB_KAFKA_BOOTSTRAP_SERVERS`   | `localhost:9092`                               | Kafka bootstrap servers                    |
| `PAYMENTLAB_SERVER_PORT`               | `8080`                                         | HTTP port                                  |
| `PAYMENTLAB_RISK_HIGH_VALUE_THRESHOLD` | `10000.00`                                     | High-value transaction threshold           |
| `PAYMENTLAB_FLYWAY_LOCATIONS`          | `classpath:db/migration,classpath:db/seed`     | Drop `db/seed` to start without seed data  |

The credentials in this repository are local development defaults only.

## Seed data

`src/main/resources/db/seed` creates four merchants with fixed identifiers:

| Merchant         | Id                                     | Status   | Currencies    | Per transaction | Daily      | Specific rules                                                          |
|------------------|----------------------------------------|----------|---------------|-----------------|------------|-------------------------------------------------------------------------|
| Baku Electronics | `11111111-1111-4111-8111-111111111111` | ACTIVE   | AZN, USD      | 5 000.00        | 20 000.00  | minimum amount 1.00                                                     |
| Caspian Travel   | `22222222-2222-4222-8222-222222222222` | ACTIVE   | AZN, EUR, USD | 25 000.00       | 100 000.00 | minimum amount 10.00, description required, high-value payments allowed |
| Nizami Coffee    | `33333333-3333-4333-8333-333333333333` | ACTIVE   | AZN           | 200.00          | 1 500.00   | minimum amount 0.50, full refunds only                                  |
| Old Town Books   | `44444444-4444-4444-8444-444444444444` | INACTIVE | AZN           | 1 000.00        | 5 000.00   | cannot accept payments while inactive                                   |

## API

| Method | Path                               | Description                                                  | Success |
|--------|------------------------------------|--------------------------------------------------------------|---------|
| POST   | `/api/merchants`                   | Register a merchant                                          | 201     |
| GET    | `/api/merchants`                   | List merchants                                               | 200     |
| GET    | `/api/merchants/{id}`              | Get a merchant                                               | 200     |
| PATCH  | `/api/merchants/{id}/status`       | Activate or deactivate a merchant                            | 200     |
| POST   | `/api/payments`                    | Authorize a payment                                          | 201     |
| GET    | `/api/payments/{id}`               | Get a payment                                                | 200     |
| GET    | `/api/payments`                    | Transaction history (`merchantId`, `status`, `page`, `size`) | 200     |
| POST   | `/api/payments/{id}/capture`       | Capture an authorized payment                                | 200     |
| POST   | `/api/payments/{id}/cancel`        | Cancel an authorized payment                                 | 200     |
| POST   | `/api/payments/{id}/refunds`       | Refund a captured payment fully or partially                 | 201     |
| GET    | `/api/payments/{id}/refunds`       | Refund history of a payment                                  | 200     |
| GET    | `/api/payments/{id}/ledger`        | Ledger entries of a payment                                  | 200     |
| GET    | `/api/payments/{id}/notifications` | Simulated notifications recorded for a payment               | 200     |

Example:

```bash
curl -s -X POST http://localhost:8080/api/payments \
  -H 'Content-Type: application/json' \
  -d '{
        "merchantId": "11111111-1111-4111-8111-111111111111",
        "amount": 100.00,
        "currency": "AZN",
        "description": "Demo purchase"
      }'
```

### Errors

Every error response has the same shape:

```json
{
  "timestamp": "2025-06-01T10:00:00Z",
  "status": 422,
  "code": "RISK_REJECTED",
  "message": "Payment was rejected by risk validation",
  "path": "/api/payments",
  "details": [
    {
      "code": "TRANSACTION_LIMIT_EXCEEDED",
      "message": "Amount exceeds the merchant's per-transaction limit of 5000.00"
    }
  ]
}
```

| Status | Codes                                                                                              | When                                       |
|--------|----------------------------------------------------------------------------------------------------|--------------------------------------------|
| 400    | `VALIDATION_FAILED`, `MALFORMED_REQUEST`                                                           | Invalid fields, parameters or JSON         |
| 404    | `RESOURCE_NOT_FOUND`                                                                               | Unknown merchant, payment or path          |
| 409    | `INVALID_PAYMENT_STATE`, `MERCHANT_ALREADY_EXISTS`, `CONCURRENT_MODIFICATION`                      | Operation not allowed in the current state |
| 422    | `RISK_REJECTED`, `MERCHANT_RULE_VIOLATION`, `REFUND_AMOUNT_EXCEEDED`, `PARTIAL_REFUND_NOT_ALLOWED` | A business rule rejected the request       |

## Behaviour

### Payments

- Each valid `POST /api/payments` request creates a new payment.
- Amounts are positive, have at most two decimals and are stored as `numeric(19, 2)`; currencies are
  ISO 4217 codes; identifiers are UUIDs; timestamps are UTC.
- A payment belongs to an existing, active merchant.
- Authorization runs risk validation, then the merchant's own payment rules, then the simulated provider.
  A request rejected by a rule is answered with `422` and no payment is stored.
- The simulated provider approves everything except amounts whose minor units are configured under
  `paymentlab.provider.decline-codes-by-minor-units` (by default `.51` → `INSUFFICIENT_FUNDS` and
  `.57` → `TRANSACTION_NOT_PERMITTED`). A provider decline is stored as a payment in status `DECLINED`
  and returned with `201`.

State transitions:

| From                 | Action                          | To                   |
|----------------------|---------------------------------|----------------------|
| `AUTHORIZED`         | capture                         | `CAPTURED`           |
| `AUTHORIZED`         | cancel                          | `CANCELLED`          |
| `CAPTURED`           | refund of part of the amount    | `PARTIALLY_REFUNDED` |
| `CAPTURED`           | refund of the whole amount      | `REFUNDED`           |
| `PARTIALLY_REFUNDED` | refund of part of the remainder | `PARTIALLY_REFUNDED` |
| `PARTIALLY_REFUNDED` | refund of the remainder         | `REFUNDED`           |

`DECLINED`, `CANCELLED` and `REFUNDED` are final. Any other transition is rejected with
`409 INVALID_PAYMENT_STATE`.

### Risk validation

| Rule                         | Rejects when                                                                                        |
|------------------------------|-----------------------------------------------------------------------------------------------------|
| `MERCHANT_INACTIVE`          | the merchant is not `ACTIVE`                                                                        |
| `UNSUPPORTED_CURRENCY`       | the merchant does not support the currency                                                          |
| `TRANSACTION_LIMIT_EXCEEDED` | the amount is above the merchant's per-transaction limit                                            |
| `DAILY_LIMIT_EXCEEDED`       | the amount plus today's volume (UTC day, same currency) is above the merchant's daily limit         |
| `HIGH_VALUE_TRANSACTION`     | the amount reaches the high-value threshold and the merchant is not enabled for high-value payments |

Today's volume counts payments that are authorized, captured or refunded; cancelled and declined
payments do not count. Limits are compared with amounts in the payment currency without conversion.
All violated rules are reported together.

### Merchant rules

Each merchant can define a minimum transaction amount, require a description on every payment, and
restrict refunds to full refunds only.

### Refunds

- Only `CAPTURED` and `PARTIALLY_REFUNDED` payments can be refunded.
- A refund without `amount` refunds the remaining refundable amount.
- A refund can never exceed the remaining refundable amount.
- The payment moves to `PARTIALLY_REFUNDED` or `REFUNDED` according to the cumulative refunded amount.

### Ledger

The ledger is append-only and educational; it is not a certified accounting system.

| Operation | Debit                     | Credit                    | Reference      |
|-----------|---------------------------|---------------------------|----------------|
| Capture   | `CUSTOMER_FUNDS_CLEARING` | `MERCHANT_PAYABLE`        | the payment id |
| Refund    | `MERCHANT_PAYABLE`        | `CUSTOMER_FUNDS_CLEARING` | the refund id  |

Entries of one operation share an `operationId` and their debits equal their credits. Payment state,
refund and ledger entries are written in one database transaction. A database trigger rejects updates
and deletes on `ledger_entries`. The ledger endpoint returns an empty list for a payment that has no
entries.

### Events and notifications

After a state change is committed, an event is published to the Kafka topic `paymentlab.payment-events`,
keyed by payment id:

```json
{
  "eventId": "843e0b1a-c142-4817-9136-8e3d14c721c8",
  "eventType": "PAYMENT_CAPTURED",
  "timestamp": "2025-06-01T10:00:00Z",
  "aggregateId": "f3bea581-b7db-4116-ba02-376f1e738468",
  "merchantId": "11111111-1111-4111-8111-111111111111",
  "attributes": { "amount": "100.00", "currency": "AZN", "status": "CAPTURED" }
}
```

Event types: `PAYMENT_AUTHORIZED`, `PAYMENT_CAPTURED`, `PAYMENT_CANCELLED`, `PAYMENT_REFUNDED`,
`PAYMENT_DECLINED`. A consumer in the same application (`paymentlab-notifications` group) stores one
notification record per event. No email, SMS or other external notification is sent.

## Tests

```bash
./gradlew test
```

Unit tests cover the payment state machine, ledger postings, risk rules, merchant rules and the provider
simulator. Integration tests start PostgreSQL and Kafka with Testcontainers (Docker must be running) and
exercise the REST API, refunds, ledger consistency and the Kafka event flow. The test report is written to
`build/reports/tests/test/index.html`.

## Project layout

```
src/main/java/com/paymentlab
├── merchant        merchants, limits and merchant-specific rules
├── payment         authorization, capture, cancellation, history, provider simulator
├── refund          full and partial refunds
├── ledger          append-only double-entry ledger
├── risk            risk rules evaluated before authorization
├── notification    payment events, Kafka publisher and consumer, notification records
├── common          error model, money helpers, paging
└── configuration   application properties, clock, Kafka topic, OpenAPI
src/main/resources/db
├── migration       versioned schema migrations
└── seed            local seed data
```

See [docs/architecture.md](docs/architecture.md) for the module dependencies and request flows.
