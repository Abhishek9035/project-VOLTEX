# VOLTEX EV Charging Platform

Java 21 + Spring Boot 4.2 + Maven multi-module monorepo.

## Modules
- `backend/api-gateway`: API entry point
- `backend/user-service`: users and authentication
- `backend/station-service`: stations, connectors, availability
- `backend/command-service`: durable command acceptance and dispatch
- `backend/charging-service`: charging workflow and sessions
- `backend/billing-service`: tariffs and billing
- `backend/notification-service`: notifications
- `infrastructure`: local MySQL and Kafka
- `docs`: architecture and API contracts

Each service has its own `pom.xml`; the root POM aggregates modules and centralizes dependency versions.

## Prerequisites
- JDK 21
- Maven 3.9+
- Docker Desktop with Docker Compose

## Start infrastructure
From the repository root:
```bash
docker compose --env-file .env.example -f infrastructure/docker-compose.yml up -d
```
MySQL initialization SQL runs only when the data volume is first created. If you change it later, apply changes manually or reset the local volume (which deletes local data).

## Build
```bash
mvn clean verify
```
Tests do not need Docker: they use the `test` profile (`src/test/resources/application-test.yml`), which points each service at an in-memory H2 database in MySQL mode and runs the real Flyway migrations. Modules build in parallel (`-T1C` in `.mvn/maven.config`).

## Run one service
```bash
mvn -pl backend/command-service spring-boot:run
```
Database services need the MySQL container from "Start infrastructure". `user-service` also needs a JWT signing key. It has no default, so the service fails at startup without one:
```bash
export JWT_SECRET=$(openssl rand -base64 32)
mvn -pl backend/user-service spring-boot:run
```

Ports: Gateway 8080, User 8081, Station 8082, Command 8083, Charging 8084, Billing 8085, Notification 8086.
Health example: `http://localhost:8083/actuator/health`

## Architecture rules
1. Every service owns its business logic and data.
2. Do not access another service's tables directly.
3. Use REST for request/response and Kafka for asynchronous workflows.
4. A command must be durably stored and the required Kafka acknowledgement confirmed before returning HTTP 202.
5. Command submissions require idempotency.
6. Never commit secrets or real customer/payment data.

## Scaffold status
This is a starter structure. Business endpoints, JWT security, Kafka producers/consumers, Transactional Outbox, gateway routing, and web/mobile apps are not implemented yet.
