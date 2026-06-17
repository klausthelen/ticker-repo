#!/usr/bin/env bash
set -euo pipefail

BASE_URL="http://localhost:8080"
DIVIDER="─────────────────────────────────────────────────────────────"

print_header() {
  echo ""
  echo "$DIVIDER"
  echo "  $1"
  echo "$DIVIDER"
}

print_status() {
  local status="$1"
  if [ "$status" -ge 200 ] && [ "$status" -lt 300 ]; then
    echo "  Status: $status ✓"
  else
    echo "  Status: $status ✗"
  fi
}

# ── 1. POST /api/v1/tickers — bulk upsert ────────────────────────────────────
print_header "1 / 5  POST /api/v1/tickers  (bulk upsert)"

STATUS=$(curl -s -o /dev/null -w "%{http_code}" -X POST "$BASE_URL/api/v1/tickers" \
  -H "Content-Type: application/json" \
  -d '[
    {
      "ticker": "VOO",
      "stockValueUsd": 500.00,
      "dividendYieldPercentage": 1.5,
      "dividendPaymentDate": "2026-06-30"
    },
    {
      "ticker": "QQQM",
      "stockValueUsd": 180.00,
      "dividendYieldPercentage": 0.8,
      "dividendPaymentDate": "2026-09-15"
    }
  ]')
print_status "$STATUS"

# ── 2. GET /api/v1/tickers — full list ───────────────────────────────────────
print_header "2 / 5  GET /api/v1/tickers  (full list)"

BODY=$(curl -s -w "\n%{http_code}" -X GET "$BASE_URL/api/v1/tickers" \
  -H "Accept: application/json")
STATUS=$(echo "$BODY" | tail -n1)
RESPONSE=$(echo "$BODY" | sed '$d')
print_status "$STATUS"
echo "  Response:"
echo "$RESPONSE" | sed 's/^/    /'

# ── 3. GET /api/v1/tickers?ticker=VOO — exact-match filter ───────────────────
print_header "3 / 5  GET /api/v1/tickers?ticker=VOO  (filter)"

BODY=$(curl -s -w "\n%{http_code}" -X GET "$BASE_URL/api/v1/tickers?ticker=VOO" \
  -H "Accept: application/json")
STATUS=$(echo "$BODY" | tail -n1)
RESPONSE=$(echo "$BODY" | sed '$d')
print_status "$STATUS"
echo "  Response:"
echo "$RESPONSE" | sed 's/^/    /'

# ── 4. POST /api/v1/orders — valid order for VOO ─────────────────────────────
print_header "4 / 5  POST /api/v1/orders  (valid — VOO, \$1000)"

BODY=$(curl -s -w "\n%{http_code}" -X POST "$BASE_URL/api/v1/orders" \
  -H "Content-Type: application/json" \
  -d '{"ticker": "VOO", "amountRequestUsd": 1000}')
STATUS=$(echo "$BODY" | tail -n1)
RESPONSE=$(echo "$BODY" | sed '$d')
print_status "$STATUS"
echo "  Response:"
echo "$RESPONSE" | sed 's/^/    /'

# ── 5. POST /api/v1/orders — non-existent ticker (expect 404) ────────────────
print_header "5 / 5  POST /api/v1/orders  (invalid ticker INVALID — expect 404)"

BODY=$(curl -s -w "\n%{http_code}" -X POST "$BASE_URL/api/v1/orders" \
  -H "Content-Type: application/json" \
  -d '{"ticker": "INVALID", "amountRequestUsd": 1000}')
STATUS=$(echo "$BODY" | tail -n1)
RESPONSE=$(echo "$BODY" | sed '$d')
print_status "$STATUS"
echo "  Response:"
echo "$RESPONSE" | sed 's/^/    /'

echo ""
echo "$DIVIDER"
echo "  All tests completed."
echo "$DIVIDER"
echo ""
