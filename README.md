# ShelfCart: from monolith to microservices with Spring Boot

Companion code for the book *From Monolith to Microservices with Spring Boot: A Migration Playbook*.
One online bookshop, migrated in five stages. Each folder is a complete, runnable snapshot.

## You need
Java 21 or newer and Docker (tests and smoke scripts start PostgreSQL and Kafka). The smoke
scripts also need curl and jq.

## Run the tests
    cd 01-legacy-monolith && ./mvnw test

The same command works in every stage folder. The first run downloads images and libraries.

| Folder | Chapters | What it shows | Try it |
|---|---|---|---|
| 01-legacy-monolith | 1 to 5 | The starting point and its characterization tests | `./mvnw test`, `tools/hotspots.sh <git repo>` |
| 02-modular-monolith | 6 to 8 | Spring Modulith modules and events | `./mvnw test` |
| 03-strangler-first-service | 9 to 12 | Gateway, notification service, contract | `./smoke.sh` |
| 04-database-split | 13 to 16 | Debezium copy, reconciliation, outbox, idempotency | `./mvnw test` |
| 05-sagas-and-operations | 17 to 21 | Saga, circuit breaker, tokens, tracing | `./smoke.sh` |

To run stage 1 or 2 by hand: `docker compose up -d`, then `./mvnw spring-boot:run`.

## Not covered by these tests
Production load, cloud deployment, Kubernetes, a real payment provider or mail server, and the
export of traces to a tracing backend. Passwords and client secrets here are local defaults only.
