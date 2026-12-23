# Spring Platform (Java) — Shared Standards

This library holds the code that every FTGO Spring Boot service needs: messaging, errors, security, configuration, and observability. It also holds the Java standards that all these services share. Each service adds its own rules in its own `CLAUDE.md`.

Follow common Java and Spring practice, not the shape of the TypeScript services.

## Scope

Claude Code also loads the root `CLAUDE.md`. Its sections 1 to 13 do not apply to Java code. These rules from it still apply:

- "Working with me": reply "Done" when a task is finished, and never summarize the work.
- Never add a `Co-Authored-By` trailer or any other attribution line to a commit or a pull request.
- A change to the design updates `docs/system-design/` in the same commit.
- When a rule here blocks a good solution, stop and ask. Do not quietly break it.

## What belongs here

- Code that at least two services need, and that knows nothing about a feature. No order, account, or saga type.
- No JPA, Hibernate, or jOOQ. A service chooses how it stores its aggregates. The library uses Spring's `JdbcClient` for its own two tables, `outbox_messages` and `processed_messages`. Each service creates these tables in its Flyway migrations.
- A value that differs between services comes from configuration or from a bean of the service. Never write a service name in the library.

## Use it in a service

- Add `includeBuild("../../libs/spring-platform")` to `settings.gradle.kts`, and `implementation("com.ftgo:spring-platform")` to `build.gradle.kts`.
- Add `@Import(PlatformConfiguration.class)` to the application class. It registers the beans and the `ftgo.*` settings of the library.
- Declare one `MessageContracts` bean. It lists the contract schemas that the service sends or reads.
- Set `spring.kafka.consumer.group-id`. `EffectivelyOnce` stores it with each processed message, so it must never change.

## Package layout

Everything is under `com.ftgo.platform`:

- `messaging`: the outbox and its relay, receiving (decoder, dispatcher, duplicate check), failure handling and dead letters, the contract schemas, the retention cleanup, and the messaging health indicator.
- `json`: `JsonSchema`, which loads a JSON Schema file and reports the issues of a value as `FieldIssue`s. The JSON Schema library stays hidden behind it.
- `exception`: the exception categories and the Problem Details responses.
- `security`: the access token check, `Caller`, and `Role`.
- `config`: the shared `ftgo.*` settings and the beans built from them.
- `observability`: the correlation id filter and the tracing setup.

## Build

The library has no Gradle wrapper. A service builds it as part of its own build:

- `./gradlew build` in a service compiles the library with Error Prone and NullAway, and runs its `spotlessCheck`. It must pass with zero warnings: the compiler runs with `-Werror`.
- `./gradlew spotlessApply` in a service formats the library too. It uses Prettier Java (`prettier-plugin-java`, print width 100): a 2-space indent, and each closing `)` of a wrapped call on its own line. Spotless runs it through Node, so Node and npm must be installed.

The library copies the JSON Schema files of `libs/contracts/json-schema/` into its jar. Run `pnpm build` first when a contract changes.

A change here reaches every Java service. Build all of them, and check them by hand.

## Contracts

Message payloads are defined in `libs/contracts` as TypeBox schemas. `pnpm build` exports them as JSON Schema files to `libs/contracts/json-schema/`. Describe each payload with a Java record, and validate it against its JSON Schema file. Never change a contract from the Java side.

## Configuration

- Every environment variable keeps the name it has in `.env.example`. The `application.yml` of the service maps it once, to an `ftgo.*` property.
- Each `ftgo.*` group is a validated `@ConfigurationProperties` record. An invalid value stops the start.
- A Spring property reads the `ftgo.*` property, never the variable. When a Spring library reads its value before our records are validated, give it the value through a bean built from the record instead, such as a `ConnectionDetails` bean.

## Null safety

- Every value is non-null unless it is marked `@Nullable`. Use `org.jspecify.annotations.Nullable` only.
- NullAway checks every package under `com.ftgo` at the `ERROR` level. No `package-info.java` is needed for it.
- Never suppress a NullAway error. Fix the code, or mark the value `@Nullable` and handle the null.
- Prefer `Optional` as the return type of a lookup that can find nothing, as Spring Data does.

## Lombok

- Use `@RequiredArgsConstructor` for constructor injection, with `private final` fields. Write the constructor by hand only when a parameter needs an annotation such as `@Value`.
- `lombok.config` adds JSpecify annotations to the generated code, so NullAway understands it.

## Money and time

- Money is an integer amount in minor units (cents) plus a currency. Never a `double`.
- Time comes from the injected `java.time.Clock`. Never call `Instant.now()` without it.

## Messaging

- **Publish** with `Outbox.append(OutgoingMessage)`, inside the transaction that changes the aggregate. It runs with `Propagation.MANDATORY`, so a call outside a transaction fails. It validates the payload against its contract schema and adds the standard headers. `OutboxRelay` sends the rows to Kafka. A feature never calls `KafkaTemplate`.
- **Receive** with one `@KafkaListener` per topic. It passes each record to `MessageDispatcher`, with one `MessageHandler` per message type: the type, the payload record, and the work. The dispatcher skips a type with no handler, validates the envelope and the payload with `IncomingMessageDecoder`, and runs the work in `EffectivelyOnce`. That is one transaction, which also records the message id in `processed_messages`, so a duplicate does nothing. A service method that a handler calls uses `Propagation.MANDATORY`.
- **Commands** go to `MessageDispatcher.dispatchCommand`, with one `CommandHandler` per command type. It also names the reply type. The work and the empty `SUCCESS` reply commit in one transaction. After a `ResourceNotFoundException` or a `RuleViolationException`, that transaction rolls back, and a second one stores the message id and a `FAILURE` reply with the exception's `code` as its reason. Any other failure sends no reply and follows the rules below. The reply goes to the topic in the command's `replyTo` header.
- A new message type needs its schema path in the `MessageContracts` bean of the service, and a payload record in the feature that reads it, with every property of the schema.
- **Failures.** `FailureClass` reads the exception and its causes, and decides what happens to the record:
  - `InvalidInputException`, `ResourceNotFoundException`, or `RuleViolationException`: the dead-letter topic `<topic>.dlq` at once. For a command, the last two give a `FAILURE` reply instead.
  - Postgres or Kafka is unavailable (`ServiceUnavailableException`, a connection failure, or SQL state `08`, `53`, or `57P`): retries with back-off and no limit. The listener pauses during each back-off.
  - Any other exception: `HANDLER_MAX_ATTEMPTS` attempts, then the dead-letter topic.

  So throw the exception category that matches the problem. `MessageFailureLog` logs each retry and each dead letter once, so a handler does not log its own failure.

## Errors

- Name an exception after the problem, with the `Exception` suffix: `OrderNotFoundException`, `IllegalStateTransitionException`.
- Every exception extends one category in `exception`, and carries a stable `code` such as `order.not_found`: `InvalidInputException` (400), `ResourceNotFoundException` (404), `ConflictException` (409), `RuleViolationException` (422), or `ServiceUnavailableException` (503).
- `ProblemDetailsWriter` builds every error body, also for the security errors that never reach the advice.
- `ApiExceptionHandler`, a `@RestControllerAdvice` that extends `ResponseEntityExceptionHandler`, turns exceptions into Spring's `ProblemDetail`.
- Each Problem Details response keeps the `code`, `correlationId`, and `errors[]` fields, because the API Gateway and the clients read them.
- An invalid request body gives `request.invalid` with field issues, sorted by pointer. Bean Validation reports all its issues in one response. Jackson stops at the first value that it cannot read (an unknown property, a wrong JSON type, a value that does not convert) and gives one issue for it. So validate a value with a Bean Validation constraint on a `String` when it must be reported together with the others. A body that is not JSON, or whose root is not an object, gives `http.400`.
- Never swallow an exception. Never log an exception and then rethrow it.

## Comments

Names carry the meaning. Write a comment only for a reason that the code cannot show. No Javadoc on code that only Spring calls.

## Tests

The Java code has no unit or integration tests for now. Each phase checks its result by hand against the running system and the fixtures, with the Postman collection, Kafka UI, and `psql`.
