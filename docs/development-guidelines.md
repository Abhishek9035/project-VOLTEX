# Development Guidelines

- Java 17 and the root Maven dependency management.
- Prefer constructor injection and thin controllers.
- Keep business rules in service/domain layers.
- Validate requests and return consistent errors.
- Never log passwords, JWTs, payment secrets, or sensitive data.
- Test success, validation failures, duplicates, concurrency, and downstream failures.
- Use Flyway migrations and feature branches.
- Every cross-service API/event must have an owner and documented contract.
