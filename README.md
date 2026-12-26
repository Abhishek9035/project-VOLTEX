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
mvn -pl backend/command-service spring-boot:run -Dspring-boot.run.profiles=local
```
Database services need the MySQL container from "Start infrastructure". They have no database defaults: set `DB_URL`, `DB_USERNAME` and `DB_PASSWORD`, or use the `local` profile (`application-local.yml`), which points at the local container. Never use the `local` profile in a deployed environment.

Every service needs the JWT key in `JWT_SECRET`, and all services must use the same value: `user-service` signs tokens with it, and the other services verify them. It has no default, and a service fails at startup when the key is missing, not Base64, or shorter than 256 bits:
```bash
export JWT_SECRET=$(openssl rand -base64 32)
mvn -pl backend/user-service spring-boot:run -Dspring-boot.run.profiles=local
```

### Security in the other services
All services except `user-service` use the shared `backend/security-common` module. It denies by default: each request needs a valid `Authorization: Bearer <token>` from `user-service/login`, except `GET /actuator/health` and `/actuator/info`. The token's `role` becomes `ROLE_USER` or `ROLE_ADMIN`, so endpoints can use `@PreAuthorize("hasRole('ADMIN')")`. A service can replace the default by declaring its own `SecurityFilterChain` bean.

These services check the signature and the expiry only. They do not see a password change or a deactivated account, so such a token stays valid there until it expires (10 minutes).

### user-service access rules
- `POST /api/users/register` and `POST /api/users/login` are public. Each client address can call them 20 times a minute (429 after that).
- After 5 failed logins in 15 minutes, the email is locked for 15 minutes (429).
- A user can read, update and deactivate only their own account (403 otherwise). An `ADMIN` can manage any account. Only the owner can change a password.
- Registration always creates a `USER`. To make an admin, update the database: `UPDATE users SET role = 'ADMIN' WHERE email = '...';`
- Changing a password invalidates all tokens issued before the change.
- The rate limit and the login lock are kept in memory, per instance.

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
