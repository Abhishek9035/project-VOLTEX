# api-gateway

Java 17 / Spring Boot service module.

- Port: 8080
- Health check: `http://localhost:8080/actuator/health`
- Run from repository root: `mvn -pl backend/api-gateway spring-boot:run`
- Build: `mvn -pl backend/api-gateway clean verify`

Business APIs are not implemented in this scaffold yet.
