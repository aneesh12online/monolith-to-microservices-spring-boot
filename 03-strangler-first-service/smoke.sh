#!/usr/bin/env bash
# Runs the whole strangler setup on this machine and checks that the old and new
# notification code produce the same messages. Needs Docker, Java 21, curl and jq.
set -euo pipefail
cd "$(dirname "$0")"
mvn -q -B -DskipTests package
docker compose up -d --wait
pids=()
trap 'kill "${pids[@]}" 2>/dev/null || true; docker compose down -v >/dev/null 2>&1' EXIT
start() { java -jar "$1" --server.port="$2" >"/tmp/$3.log" 2>&1 & pids+=($!); }
start monolith/target/monolith-1.0.0.jar 8081 monolith
start notification-service/target/notification-service-1.0.0.jar 8082 notification
start gateway/target/gateway-1.0.0.jar 8080 gateway
for port in 8081 8082 8080; do
  until curl -s -o /dev/null "http://localhost:$port/api/notifications"; do sleep 1; done
done

for i in 1 2 3; do
  curl -sf -o /dev/null -H 'Content-Type: application/json' \
    -d "{\"customerId\":1,\"items\":{\"3\":$i}}" http://localhost:8080/api/orders
done
sleep 5

old=$(curl -sf http://localhost:8080/api/notifications | jq -S .)
new=$(curl -sf -H 'X-Preview: true' http://localhost:8080/api/notifications | jq -S .)
echo "old: $(jq length <<<"$old") messages, new: $(jq length <<<"$new") messages"
diff <(echo "$old") <(echo "$new") && echo "PARITY OK"
