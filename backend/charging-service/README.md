# charging-service

Java 17 / Spring Boot service module.

- Port: 8084
- Health check: `http://localhost:8084/actuator/health`
- Run from repository root: `mvn -pl backend/charging-service spring-boot:run`
- Build: `mvn -pl backend/charging-service clean verify`

Business APIs are not implemented in this scaffold yet.
