# command-service

Java 17 / Spring Boot service module.

- Port: 8083
- Health check: `http://localhost:8083/actuator/health`
- Run from repository root: `mvn -pl backend/command-service spring-boot:run`
- Build: `mvn -pl backend/command-service clean verify`

Business APIs are not implemented in this scaffold yet.
