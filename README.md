# portal-common

Shared library for the self service portal microservices:

- `ApiException` and `GlobalExceptionHandler`: one error shape, `{ "code": "...", "message": "..." }`.
- `OpaClient`: asks Open Policy Agent for decisions. Fails closed.
- `BffClient`: a `RestClient` aimed at the BFF (`portal.bff.url`) that sends the shared
  `X-Internal-Token` (`portal.internal-token`). Every service-to-service call uses it.
- `EventPublisher`: publishes events to Kafka as JSON. Inside a transaction it sends after the
  commit. Best effort: a broker failure is logged and never breaks the user's request.
- `events.*`: the event contract shared by every service (topics and payload records).
- `OpenApiConfig`: the service's OpenAPI document (springdoc, `/v3/api-docs`), with the BFF as server
  so "Try it out" in the BFF's Swagger UI goes through the BFF.
- `KafkaHealthIndicator`: the `kafka` component of `/actuator/health`.
- Actuator with the Prometheus registry, so every service has `/actuator/prometheus`.
- `KafkaConfig`: creates the portal topics and their `.DLT` dead-letter topics, and gives every
  `@KafkaListener` retries with back-off before a failing message is dead-lettered.

## Events

| Topic | Payload | Producer | Consumer | Key |
|---|---|---|---|---|
| `portal.audit` | `AuditEvent` | every service and the BFF | audit-service | requestId (or none) |
| `portal.notifications` | `NotificationEvent`, `NotificationResolutionEvent` | request, provisioning | notification-service | recipient |
| `portal.provisioning.requested` | `ProvisioningRequested` | request-service | provisioning-service | requestId |
| `portal.provisioning.completed` | `ProvisioningCompleted` | provisioning-service | request-service | requestId |

Delivery is at least once. Every event carries an `eventId`; consumers drop duplicates.
Approval reminders carry a request ID. When an approver completes or delegates that step, the
request service publishes a resolution event keyed by that approver; notification-service marks
only that person's matching approval reminders as read.

Each service needs the broker address (`KAFKA_BOOTSTRAP_SERVERS`, default `localhost:9092`). Topic
partitions and replicas: `portal.kafka.partitions` (3) and `portal.kafka.replication-factor` (1;
use 3 on a real cluster).

Services pick these up with `@SpringBootApplication(scanBasePackages = "com.mishcon.portal")`.

## Use

```
mvn install
```

Then depend on it:

```xml
<dependency>
  <groupId>com.mishcon.portal</groupId>
  <artifactId>portal-common</artifactId>
  <version>1.0.0-SNAPSHOT</version>
</dependency>
```

Service Docker images build it from source: pass this folder as the `portal-common` build context.
To share it without the source, publish it to a Maven registry (for example GitHub Packages) and
remove the install step from the services' Dockerfiles and CI.
