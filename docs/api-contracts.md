# Initial API Contracts (proposed)

## User Service
- `POST /api/users/register`
- `POST /api/users/login`
- `GET /api/users/me`
- `PATCH /api/users/me`

## Station Service
- `GET /api/stations`
- `GET /api/stations/{stationId}`
- `GET /api/stations/{stationId}/connectors`
- `GET /api/connectors/{connectorId}`

## Command Service
- `POST /api/commands` (requires `Idempotency-Key`)
- `GET /api/commands/{commandId}`

## Initial versioned event names
- `voltex.command.requested.v1`
- `voltex.command.accepted.v1`
- `voltex.charging.session-started.v1`
- `voltex.charging.session-ended.v1`
- `voltex.billing.completed.v1`
- `voltex.notification.requested.v1`

Review contracts with the team before implementing cross-service integrations.
