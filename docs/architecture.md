# VOLTEX Initial Architecture

```text
Desktop Web (React)        Android (React Native + Expo)
            \                 /
                 API Gateway
                     |
     +---------------+----------------+
     |               |                |
 User Service   Station Service   Command Service
     |               |                |
 MySQL schema   MySQL schema   MySQL schema + Outbox
                                      |
                                    Kafka
                                      |
                         +------------+-----------+
                         |            |           |
                     Charging      Billing   Notification
                      Service      Service     Service
                         |
                 Charger Simulator
                         |
                  Future OCPP adapter
```

## Ownership
- User Service: identity and profile data.
- Station Service: station and connector metadata.
- Command Service: commands, idempotency records and outbox.
- Charging Service: sessions and energy measurements.
- Billing Service: tariffs, invoices and payment state.
- Notification Service: notification delivery state.

## Reliability
Persist before acknowledging commands; use Transactional Outbox; assume messages may be delivered more than once; make consumers idempotent; explicitly model state transitions, retries, timeouts, dead-letter handling, and observability.
