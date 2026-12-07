#!/usr/bin/env bash
set -euo pipefail

BASE_URL="${PAYMENTLAB_BASE_URL:-http://localhost:8080}"
ELECTRONICS_MERCHANT_ID="11111111-1111-4111-8111-111111111111"
INACTIVE_MERCHANT_ID="44444444-4444-4444-8444-444444444444"

BODY=""

pretty() {
  if command -v python3 >/dev/null 2>&1; then
    python3 -m json.tool 2>/dev/null || cat
  else
    cat
  fi
}

call() {
  local expected="$1" method="$2" path="$3" payload="${4:-}"
  local response status
  echo
  echo ">>> ${method} ${path}"
  if [[ -n "${payload}" ]]; then
    echo "    ${payload}"
    response="$(curl -sS -X "${method}" "${BASE_URL}${path}" \
      -H 'Content-Type: application/json' -d "${payload}" -w $'\n%{http_code}')"
  else
    response="$(curl -sS -X "${method}" "${BASE_URL}${path}" -w $'\n%{http_code}')"
  fi
  status="${response##*$'\n'}"
  BODY="${response%$'\n'*}"
  echo "<<< HTTP ${status}"
  [[ -n "${BODY}" ]] && echo "${BODY}" | pretty
  if [[ "${status}" != "${expected}" ]]; then
    echo "Expected HTTP ${expected} but received ${status}" >&2
    exit 1
  fi
}

first_id() {
  echo "${BODY}" | sed -n 's/^{"id":"\([0-9a-f-]*\)".*/\1/p'
}

section() {
  echo
  echo "=== $1 ==="
}

section "Health"
call 200 GET /actuator/health

section "Merchants"
call 200 GET "/api/merchants/${ELECTRONICS_MERCHANT_ID}"
call 201 POST /api/merchants "{\"name\":\"Demo Merchant $(date +%s)\",\"supportedCurrencies\":[\"AZN\",\"USD\"],\"perTransactionLimit\":1500.00,\"dailyLimit\":6000.00,\"minTransactionAmount\":1.00}"
DEMO_MERCHANT_ID="$(first_id)"
call 200 GET "/api/merchants/${DEMO_MERCHANT_ID}"

section "Authorize and capture"
call 201 POST /api/payments "{\"merchantId\":\"${ELECTRONICS_MERCHANT_ID}\",\"amount\":100.00,\"currency\":\"AZN\",\"description\":\"Demo purchase\"}"
PAYMENT_ID="$(first_id)"
call 200 GET "/api/payments/${PAYMENT_ID}"
call 200 POST "/api/payments/${PAYMENT_ID}/capture"

section "Partial refund, then refund of the remaining amount"
call 201 POST "/api/payments/${PAYMENT_ID}/refunds" '{"amount":30.00,"reason":"Customer returned one item"}'
call 201 POST "/api/payments/${PAYMENT_ID}/refunds" '{"reason":"Order fully returned"}'
call 200 GET "/api/payments/${PAYMENT_ID}/refunds"
call 200 GET "/api/payments/${PAYMENT_ID}"

section "Ledger and notifications for the payment"
call 200 GET "/api/payments/${PAYMENT_ID}/ledger"
sleep 2
call 200 GET "/api/payments/${PAYMENT_ID}/notifications"

section "Authorize and cancel"
call 201 POST /api/payments "{\"merchantId\":\"${DEMO_MERCHANT_ID}\",\"amount\":49.90,\"currency\":\"USD\",\"description\":\"Demo order to cancel\"}"
CANCELLED_PAYMENT_ID="$(first_id)"
call 200 POST "/api/payments/${CANCELLED_PAYMENT_ID}/cancel"
call 409 POST "/api/payments/${CANCELLED_PAYMENT_ID}/capture"

section "Simulated provider decline (amounts ending in .51)"
call 201 POST /api/payments "{\"merchantId\":\"${ELECTRONICS_MERCHANT_ID}\",\"amount\":20.51,\"currency\":\"AZN\",\"description\":\"Demo declined purchase\"}"

section "Validation and risk errors"
call 400 POST /api/payments '{"amount":-1,"currency":"AZ"}'
call 422 POST /api/payments "{\"merchantId\":\"${ELECTRONICS_MERCHANT_ID}\",\"amount\":6000.00,\"currency\":\"AZN\",\"description\":\"Above per-transaction limit\"}"
call 422 POST /api/payments "{\"merchantId\":\"${ELECTRONICS_MERCHANT_ID}\",\"amount\":10.00,\"currency\":\"EUR\",\"description\":\"Unsupported currency\"}"
call 422 POST /api/payments "{\"merchantId\":\"${INACTIVE_MERCHANT_ID}\",\"amount\":10.00,\"currency\":\"AZN\",\"description\":\"Inactive merchant\"}"

section "Transaction history"
call 200 GET "/api/payments?merchantId=${ELECTRONICS_MERCHANT_ID}&page=0&size=5"
call 200 GET "/api/payments?status=CANCELLED&size=5"

echo
echo "Demo completed successfully."
