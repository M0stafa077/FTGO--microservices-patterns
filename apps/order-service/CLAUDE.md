# Order Service (Java) — Engineering Standards

This is the FTGO Order Service, rebuilt in Java 21 and Spring Boot 4.2. It replaces the TypeScript service in `apps/order-service-ts`. The plan is `docs/order-service-java/plans/order-service-java.md`.

It is a standard Spring Boot application. Follow common Java and Spring practice, not the shape of the TypeScript services.

## Scope

Claude Code also loads the root `CLAUDE.md`. Its sections 1 to 13 do not apply here. These rules from it still apply:

- "Working with me": reply "Done" when a task is finished, and never summarize the work.
- Never add a `Co-Authored-By` trailer or any other attribution line to a commit or a pull request.
- A change to the design updates `docs/system-design/` in the same commit.
- When a rule here blocks a good solution, stop and ask. Do not quietly break it.

## The contract

The other services, the API Gateway, and the Order History Service must not notice the change from TypeScript to Java. Section 1.3 of the plan lists what must stay exactly the same: HTTP, Kafka topics, headers, keys, payloads, consumer groups, dead-letter topics, database tables, environment variable names, and health endpoints.

The TypeScript service is the reference for every detail. Its behavior is recorded in `docs/order-service-java/fixtures/`. Compare every change that touches HTTP, Kafka, or the database with these fixtures.

Message payloads are defined in `libs/contracts` as TypeBox schemas. `pnpm build` exports them as JSON Schema files to `libs/contracts/json-schema/`. Describe each payload with a Java record, and validate it against its JSON Schema file. Never change a contract from the Java side.

Never run this service and the TypeScript service at the same time (plan, section 1.2).

## Build

Run every command from `apps/order-service`.

- `./gradlew build` compiles with Error Prone and NullAway, and runs `spotlessCheck`. It must pass with zero warnings: the compiler runs with `-Werror`.
- `./gradlew spotlessApply` formats the code with google-java-format.
- `./gradlew bootRun` starts the service on port 8082. It reads the root `.env`, and a real environment variable wins over the file. Start the Consumer Service too: the service loads the access-token keys from its JWKS.

Gradle builds this service on its own. It has no `package.json`, and the root pnpm scripts do not call it.

## Package layout

Package by feature under `com.ftgo.orderservice`:

- `order`: `Order`, `OrderLineItem`, `OrderState`, `OrderRepository`, `OrderService`, `OrderController`, and `dto/`.
- `restaurant`: the restaurant replica, with `Restaurant`, `MenuItem`, `RestaurantRepository`, `RestaurantService`, and the event listener.
- `saga`: the saga orchestrator, `CreateOrderSaga`, `CancelOrderSaga`, and `ReviseOrderSaga`.
- `messaging`: the outbox, the relay, and the duplicate check.
- `config`, `security`, `exception`, and `observability`: the cross-cutting parts. `observability` holds the correlation id filter and the tracing setup.

## Configuration

- Every environment variable keeps the name it has in `.env.example`. `application.yml` maps it once, to an `ftgo.*` property.
- Each `ftgo.*` group is a validated `@ConfigurationProperties` record in `config`. An invalid value stops the start.
- A Spring property reads the `ftgo.*` property, never the variable. When a Spring library reads its value before our records are validated, give it the value through a bean built from the record instead, such as a `ConnectionDetails` bean.

## Null safety

- Every value is non-null unless it is marked `@Nullable`. Use `org.jspecify.annotations.Nullable` only.
- NullAway checks every package under `com.ftgo.orderservice` at the `ERROR` level. No `package-info.java` is needed for it.
- Never suppress a NullAway error. Fix the code, or mark the value `@Nullable` and handle the null.
- Prefer `Optional` as the return type of a lookup that can find nothing, as Spring Data does.

## Lombok

- Use `@RequiredArgsConstructor` for constructor injection, with `private final` fields.
- Use `@Getter` on entities, and `@NoArgsConstructor(access = AccessLevel.PROTECTED)` for the constructor JPA needs.
- Never use `@Data` on an entity. Its `equals`, `hashCode`, and `toString` break with JPA relations.
- No public setters on an entity. State changes go through methods that check the rules, such as `order.approve()` and `order.cancel()`.
- `lombok.config` adds JSpecify annotations to the generated code, so NullAway understands it.

## Persistence

- `Order`, `OrderLineItem`, `Restaurant`, and `MenuItem` are `@Entity` classes. `DeliveryInformation`, `Address`, and `Money` are `@Embeddable`.
- Each aggregate has a `JpaRepository`: `OrderRepository` and `RestaurantRepository`.
- Ids are `UUID` values that the code assigns. Never use `@GeneratedValue`, because other services use the order id.
- `@Version` maps the `version` column for optimistic locking.
- Flyway owns the schema. Hibernate only validates it (`ddl-auto=validate`), and `open-in-view` is off.
- Flyway makes `V1` the baseline on an existing `order_db`. A database that Flyway created has no Kysely history, so the TypeScript `migrate` fails on it. While `apps/order-service-ts` exists, create a new `order_db` with the TypeScript `migrate`.
- Money is an integer amount in minor units (cents) plus a currency. Never a `double`.
- Time comes from the injected `java.time.Clock`. Never call `Instant.now()` without it.

## Errors

- Name an exception after the problem, with the `Exception` suffix: `OrderNotFoundException`, `IllegalStateTransitionException`, `UnknownRestaurantException`.
- Every exception extends one category in `exception`, and carries a stable `code` such as `order.not_found`: `InvalidInputException` (400), `ResourceNotFoundException` (404), `ConflictException` (409), `RuleViolationException` (422), or `ServiceUnavailableException` (503).
- `ProblemDetailsWriter` builds every error body, also for the security errors that never reach the advice.
- A `@RestControllerAdvice` that extends `ResponseEntityExceptionHandler` turns exceptions into Spring's `ProblemDetail`.
- Each Problem Details response keeps the `code`, `correlationId`, and `errors[]` fields of the fixtures, because the API Gateway and the clients read them.
- Never swallow an exception. Never log an exception and then rethrow it.

## Comments

Names carry the meaning. Write a comment only for a reason that the code cannot show. No Javadoc on code that only Spring calls.

## Tests

The service has no unit or integration tests for now. Each phase checks its result by hand against the running system and the fixtures, with the Postman collection, Kafka UI, and `psql`.
