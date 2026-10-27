# project-VOLTEX
Project Roadmap, Microservices Architecture & Technology Stack

Project Overview

VOLTEX is an asynchronous, event-driven EV Charging Platform designed to help users discover EV charging stations, check connector availability, initiate and monitor charging sessions, manage payments, and receive notifications.

The goal is to build a production-oriented, scalable microservices architecture using Java 17, Spring Boot, MySQL, Apache Kafka, and modern web and mobile technologies, with a free-first development and deployment strategy.

1. Technology Stack

- Backend: Java 17, Spring Boot, Maven
- Architecture: Microservices, REST APIs, Event-Driven Architecture
- Database: MySQL 8.x, with logically isolated databases or schemas per service
- Messaging: Apache Kafka, Spring Kafka
- Reliability: Transactional Outbox, Idempotency, Retries, Dead-Letter Topics
- Database Migrations: Flyway
- Security: Spring Security, JWT-based authentication
- Desktop Web Application: React, TypeScript, Vite
- Android Application: React Native, Expo
- Infrastructure: Docker, Docker Compose
- Testing: JUnit 5, Mockito, Testcontainers
- CI/CD: GitHub Actions
- Monitoring: Spring Boot Actuator, Micrometer, Prometheus, Grafana
- Charger Integration: Charger Simulator initially, OCPP integration in a later phase

2. Microservices and Their Responsibilities

1. API Gateway

The single entry point for frontend applications.

Responsibilities:

- Route requests to the appropriate microservice.
- Handle authentication-related request checks.
- Apply rate limiting and request validation where appropriate.
- Provide a consistent API entry point for web and mobile clients.

2. User Service

Responsible for user identity and account management.

Responsibilities:

- User registration and login.
- Profile management.
- Authentication and authorization integration.
- User roles and account status.
- Secure access to user-specific information.

3. Station Service

Responsible for EV charging station discovery and availability information.

Responsibilities:

- Manage charging station details and locations.
- Maintain charger and connector metadata.
- Provide station search and filtering.
- Expose connector availability and operational status.
- Support station details, connector types, and charging power information.

4. Command Service

Responsible for creating, validating, persisting, and tracking charging commands.

Responsibilities:

- Handle START_CHARGING and STOP_CHARGING requests.
- Generate unique command IDs.
- Prevent duplicate requests through idempotency.
- Persist commands in MySQL.
- Publish command events to Kafka using the Transactional Outbox pattern.
- Track command lifecycle and processing status.
- Support reliable retries and failure recovery.

The API returns HTTP 202 Accepted only after the command is durably accepted and the required Kafka acknowledgement has been received. This does not mean charging has already started.

5. Charging Service

Responsible for charging workflows and session management.

Responsibilities:

- Consume charging-related events from Kafka.
- Coordinate charging session creation and state transitions.
- Process charger simulator responses.
- Track session start and stop times.
- Record energy consumption and session duration.
- Handle charging failures and session interruptions.
- Publish session lifecycle events to Kafka.

6. Billing Service

Responsible for calculating charging costs and maintaining billing records.

Responsibilities:

- Calculate charging costs based on energy consumption and configured tariffs.
- Generate session billing records.
- Maintain payment and billing statuses.
- Integrate with a payment provider through a dedicated adapter when required.
- Process billing events idempotently.
- Handle payment failures and reconciliation.

Initial development will use a mock payment adapter. Real payment integration will be added later.

7. Notification Service

Responsible for delivering charging-related notifications.

Responsibilities:

- Notify users when charging starts or stops.
- Send session completion and billing notifications.
- Communicate charging failures and important status changes.
- Consume relevant Kafka events.
- Support email or push notifications through suitable providers.

Initially, notifications can be logged locally or simulated before integrating external providers.

8. Charger Simulator

A development component that simulates the behaviour of EV chargers.

Responsibilities:

- Simulate charger availability.
- Accept simulated start and stop operations.
- Generate charging session events.
- Simulate energy consumption and session duration.
- Reproduce charger failures, timeouts, and disconnections for testing.

OCPP integration with real chargers will be introduced in a later phase.

3. End-to-End Charging Workflow

Example: A user starts an EV charging session.

1. The user selects a station and connector in the web or Android application.
2. The API Gateway routes the request to the Command Service.
3. The Command Service validates the request and checks idempotency.
4. The command is persisted in MySQL, with an associated Transactional Outbox record.
5. The outbox publisher sends the command event to Apache Kafka.
6. Once Kafka acknowledges the event, the API returns HTTP 202 Accepted.
7. The Charging Service consumes the event and coordinates the charging workflow.
8. The Charger Simulator processes the simulated charging operation.
9. Session status and charging-related events are updated and published.
10. The Billing Service calculates the cost when the required session data is available.
11. The Notification Service communicates relevant updates to the user.
12. The frontend retrieves the latest command and charging session status.

The workflow must account for duplicate events, retries, timeouts, concurrent requests, partial failures, and service restarts.

4. Frontend Applications

Desktop Web Application

Built with React, TypeScript, and Vite.

Features:

- User registration and login.
- Charging station discovery.
- Station and connector availability.
- Start and stop charging.
- Live session status.
- Charging history and billing details.
- User profile and notifications.

Android Application

Built with React Native and Expo.

Features:

- Mobile-friendly authentication.
- Charging station discovery.
- Connector selection.
- Start and stop charging.
- Session monitoring.
- Charging history and notifications.

Both applications will use the same backend APIs.

5. Development Roadmap

Phase 1: Foundation

- Set up the GitHub monorepo.
- Configure Java 17, Maven, and Spring Boot.
- Set up MySQL and Flyway migrations.
- Create Docker Compose infrastructure.
- Establish coding standards and automated tests.

Phase 2: Core Backend

- Implement API Gateway.
- Build User Service and Station Service.
- Define API contracts and database ownership.
- Add authentication and authorization.

Phase 3: Asynchronous Command Processing

- Build Command Service.
- Integrate Apache Kafka.
- Implement the Transactional Outbox pattern.
- Add idempotency and command status tracking.
- Implement retry and failure-handling strategies.

Phase 4: Charging Workflow

- Build Charging Service.
- Implement the Charger Simulator.
- Add session lifecycle management.
- Test concurrent start and stop requests.
- Handle timeouts, duplicate events, and charger failures.

Phase 5: Billing and Notifications

- Implement Billing Service.
- Add tariff and cost calculations.
- Integrate a mock payment adapter.
- Build Notification Service.
- Test billing consistency and duplicate event handling.

Phase 6: Desktop Application

- Build the React web application.
- Integrate backend APIs.
- Implement station discovery, charging controls, and session history.

Phase 7: Android Application

- Build the React Native application using Expo.
- Integrate the same backend APIs.
- Test on an Android emulator and physical device.

Phase 8: Testing and Reliability

- Write unit and integration tests.
- Use Testcontainers for MySQL and Kafka integration testing.
- Test concurrency, idempotency, retries, and service failures.
- Validate database transactions and event-processing behaviour.

Phase 9: Observability and CI/CD

- Add structured logging and correlation IDs.
- Configure health checks and application metrics.
- Set up Prometheus and Grafana.
- Configure GitHub Actions for automated builds and tests.

Phase 10: Deployment and Advanced Integration

- Run the complete platform locally through Docker Compose.
- Explore suitable free-tier hosting options.
- Use temporary HTTPS tunnels for remote demonstrations where appropriate.
- Introduce OCPP integration with compatible chargers or a protocol simulator.
- Evaluate scaling, security, resilience, and production deployment requirements.

6. Development and Deployment Strategy

The project will follow a free-first approach using open-source technologies.

Initially, all backend services, MySQL, and Kafka will run locally through Docker Compose. The desktop application will run in a browser, while the Android application will connect to the same backend.

Remote deployment will depend on available free-tier limits. A fully hosted, always-on microservices environment with MySQL and Kafka is not guaranteed to remain free.

7. Engineering Principles

- Each microservice owns its business logic and data.
- Services communicate through REST APIs or Kafka events where appropriate.
- Database transactions and event publishing must be designed for reliability.
- Commands and events must support idempotent processing.
- Failures must be observable and recoverable.
- Code must be testable, maintainable, and reviewed.
- Security, concurrency, and performance must be considered from the beginning.
- Architecture decisions should be documented and justified.

Project Objective: Build VOLTEX as a practical, end-to-end EV Charging Platform that demonstrates Java backend engineering, microservices architecture, event-driven communication, concurrency, distributed-system reliability, and web and mobile application development.
