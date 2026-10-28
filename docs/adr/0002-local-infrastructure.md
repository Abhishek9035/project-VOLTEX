# ADR 0002: Local MySQL and Kafka

Status: Accepted for initial development.

Decision: Run MySQL and Kafka locally through Docker Compose to avoid paid cloud dependency during development.

Consequences: Developers need Docker Desktop. Local endpoints are MySQL `localhost:3306` and Kafka `localhost:9092`. Credentials are development placeholders only.
