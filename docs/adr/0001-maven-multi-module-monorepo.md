# ADR 0001: Maven Multi-Module Monorepo

Status: Accepted for initial development.

Decision: Keep each microservice in its own Maven module within one repository.

Rationale: Centralized dependency/version management with clear service ownership. Each service can be built and packaged independently. Do not share persistence entities across services.
