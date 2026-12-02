# portal-common

Shared library for the self service portal microservices:

- `ApiException` and `GlobalExceptionHandler`: one error shape, `{ "code": "...", "message": "..." }`.
- `OpaClient`: asks Open Policy Agent for decisions. Fails closed.
- `BffClient`: a `RestClient` aimed at the BFF (`portal.bff.url`) that sends the shared
  `X-Internal-Token` (`portal.internal-token`). Every service-to-service call uses it.
- `EventPublisher`: writes audit entries and notifications through the BFF. Best effort.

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
