#!/usr/bin/env bash
# Starts the split system with real tokens and checks an order, a declined payment
# and an outage. Needs Docker, Java 21, curl and jq.
set -euo pipefail
cd "$(dirname "$0")"
mvn -q -B -DskipTests package
docker compose up -d --wait
pids=()
trap 'kill "${pids[@]}" 2>/dev/null || true; docker compose down -v >/dev/null 2>&1' EXIT
start() { java -jar "$1/target/$1-1.0.0.jar" >"/tmp/$1.log" 2>&1 & pids+=($!); }
wait_for() { until curl -s -o /dev/null "$1"; do sleep 1; done; }
start auth-server
start inventory-service; inventory_pid=$!
start orders-app
wait_for http://localhost:9000/oauth2/jwks
wait_for http://localhost:8083/api/stock/1
wait_for http://localhost:8080/api/books

order() {
  curl -s -o /dev/null -w '%{http_code}' -H 'Content-Type: application/json' \
    -d "{\"customerId\":1,\"items\":$1}" http://localhost:8080/api/orders
}
stock() { curl -s "http://localhost:8083/api/stock/$1" | jq .quantity; }
expect() { [ "$2" = "$3" ] && echo "ok: $1 ($3)" || { echo "FAIL: $1 expected $2 got $3"; exit 1; }; }

expect "order accepted" 201 "$(order '{"1":2}')"
expect "stock taken in the service" 18 "$(stock 1)"
expect "payment declined" 402 "$(order '{"3":20}')"
expect "stock given back" 100 "$(stock 3)"
expect "no token, no reservation" 401 "$(curl -s -o /dev/null -w '%{http_code}' -X DELETE \
  http://localhost:8083/api/reservations/00000000-0000-0000-0000-000000000000)"
kill "$inventory_pid"; sleep 3
expect "inventory down" 503 "$(order '{"1":1}')"
