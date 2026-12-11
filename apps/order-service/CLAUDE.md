# Order Service (Java) — Engineering Standards

This is the FTGO Order Service, rebuilt in Java 21 and Spring Boot 4.2. It replaced the TypeScript Order Service, which phase 12.8 removed. The plan is `docs/order-service-java/plans/order-service-java.md`.

It is a standard Spring Boot application. Follow common Java and Spring practice, not the shape of the TypeScript services.

## Scope

Claude Code also loads the root `CLAUDE.md`. Its sections 1 to 13 do not apply here. These rules from it still apply:

- "Working with me": reply "Done" when a task is finished, and never summarize the work.
- Never add a `Co-Authored-By` trailer or any other attribution line to a commit or a pull request.
- A change to the design updates `docs/system-design/` in the same commit.
- When a rule here blocks a good solution, stop and ask. Do not quietly break it.

## The contract

The other services, the API Gateway, and the Order History Service must not notice the change from TypeScript to Java. Section 1.3 of the plan lists what must stay exactly the same: HTTP, Kafka topics, headers, keys, payloads, consumer groups, dead-letter topics, database tables, environment variable names, and health endpoints.

The fixtures in `docs/order-service-java/fixtures/` record how the TypeScript service behaved. They stay the reference for every detail. Compare every change that touches HTTP, Kafka, or the database with them.

Message payloads are defined in `libs/contracts` as TypeBox schemas. `pnpm build` exports them as JSON Schema files to `libs/contracts/json-schema/`. Describe each payload with a Java record, and validate it against its JSON Schema file. Never change a contract from the Java side.

## Build

Run every command from `apps/order-service`.

- `./gradlew build` compiles with Error Prone and NullAway, and runs `spotlessCheck`. It must pass with zero warnings: the compiler runs with `-Werror`.
- `./gradlew spotlessApply` formats the code with Prettier Java (`prettier-plugin-java`, print width 100): a 2-space indent, and each closing `)` of a wrapped call on its own line. Spotless runs it through Node, so Node and npm must be installed.
- `./gradlew bootRun` starts the service on port 8082. It reads the root `.env`, and a real environment variable wins over the file. Start the Consumer Service too: the service loads the access-token keys from its JWKS.

Gradle builds this service on its own. It has no `package.json`, and the root pnpm scripts do not call it.

## Package layout

Package by feature under `com.ftgo.orderservice`:

- `order`: `OrderState`, `OrderRepository`, `OrderService`, `OrderController`, `entities/` (`Order`, `OrderLineItem`, and the embeddables), `dtos/`, `exceptions/`, and `domainevents/`.
- `restaurant`: the restaurant replica, with `Restaurant`, `MenuItem`, `RestaurantRepository`, `RestaurantService`, and the event listener.
- `saga`: the saga orchestrator and its public API (`SagaDefinition`, `SagaStep`, `ParticipantCommand`, `LocalAction`, `SagaOrchestrator.start`). Each saga has its own package with its definition, data, and starter: `saga/createorder`, `saga/cancelorder`, and `saga/reviseorder`. The engine internals (`SagaExecution`, `SagaInstance`) stay package-private. `saga/command` holds the command payload records, and `saga/reply` the reply payload records.
- `messaging`: the outbox and its relay, receiving (decoder, dispatcher, duplicate check), failure handling and dead letters, the contract schemas, the retention cleanup, and the messaging health indicator.
- `money`: `Money`, which `restaurant` and `order` share.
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

- `Order`, `OrderLineItem`, and `Restaurant` are `@Entity` classes. `MenuItem`, `DeliveryInformation`, `Address`, and `Money` are `@Embeddable`.
- `Restaurant` keeps its menu as an `@ElementCollection` of `MenuItem` with an `@OrderColumn`. A revision sets a new list and never changes the old one. Hibernate then deletes the old rows before it inserts the new ones, so the `(restaurant_id, id)` and `(restaurant_id, position)` keys hold.
- Each aggregate has a `JpaRepository`: `OrderRepository` and `RestaurantRepository`.
- Aggregate ids are `UUID` values that the code assigns. Never use `@GeneratedValue` on them, because other services use the order id. The outbox row is the exception: Postgres assigns its `id`, and the message id is the separate `message_id` column.
- `@Version` maps the `version` column for optimistic locking. An entity with an assigned id and no `@Version` implements `Persistable`, like `Restaurant`. Otherwise `save` runs `merge` and reads the row before it inserts it.
- A request that changes an existing aggregate saves it with `saveAndFlush`, and turns `OptimisticLockingFailureException` into a `ConflictException`, such as `OrderChangedConcurrentlyException` (409 `aggregate.concurrent_modification`). The flush runs the version check inside the method, before `save` publishes the domain events, so a stale change starts no saga. A method that a saga step calls keeps `save`: the error handler retries the message after a version conflict.
- NullAway checks that the Lombok no-argument constructor of an entity or embeddable initializes every non-null field. It skips the check in a class where a field has a JPA annotation. So an `@Embeddable` such as `Address` marks its required fields `@Column(nullable = false)`.
- Flyway owns the schema. Hibernate only validates it (`ddl-auto=validate`), and `open-in-view` is off.
- Flyway creates the schema on a new `order_db`. On an `order_db` that the TypeScript migrations created, `V1` is the baseline, and `V3` drops their history tables `kysely_migration` and `kysely_migration_lock`.
- Money is an integer amount in minor units (cents) plus a currency. Never a `double`. `Money` maps `amount` as an `int` and `currency` as `character(3)` (`@JdbcTypeCode(SqlTypes.CHAR)`), because the columns have those types. The owning class names the columns with `@AttributeOverride`, for example `price_amount` and `price_currency`.
- Time comes from the injected `java.time.Clock`. Never call `Instant.now()` without it.

## Messaging

- **Publish** with `Outbox.append(OutgoingMessage)`, inside the transaction that changes the aggregate. It runs with `Propagation.MANDATORY`, so a call outside a transaction fails. It validates the payload against its contract schema and adds the standard headers. `OutboxRelay` sends the rows to Kafka. A feature never calls `KafkaTemplate`.
- **Receive** with one `@KafkaListener` per topic. It passes each record to `MessageDispatcher`, with one `MessageHandler` per message type: the type, the payload record, and the work. The dispatcher skips a type with no handler, validates the envelope and the payload with `IncomingMessageDecoder`, and runs the work in `EffectivelyOnce`. That is one transaction, which also records the message id in `processed_messages`, so a duplicate does nothing. A service method that a handler calls uses `Propagation.MANDATORY`.
- **Domain events.** An aggregate such as `Order` extends Spring Data's `AbstractAggregateRoot` and calls `registerEvent` in the method that changes it. `save` on its repository publishes the events. A plain `@EventListener` in the feature, such as `OrderEventPublisher`, turns each event into a message with `Outbox.append`. It runs inside `save`, so the message commits with the change. Never use `@TransactionalEventListener` for it: by default it runs after the commit. Every change to an order calls `save`, even when dirty checking would write the row anyway, because only `save` publishes the events.
- A new message type needs its schema path in `ContractSchemas` and a payload record in the feature that reads it, with every property of the schema.
- **Sagas.** A saga is a `SagaDefinition` bean in `saga`, with one `SagaStep` per step. A step sends a command with a `ParticipantCommand`, or runs a `LocalAction` that calls a service method. A feature never appends a command with `Outbox.append` by hand. An `@EventListener` in `saga` starts the saga with `SagaOrchestrator.start`, inside the `save` that publishes the domain event, as `CreateOrderSagaStarter` does. `SagaReplyListener` reads `order-service.saga-replies` with `MessageDispatcher.dispatchReply`, which takes every reply type. A reply payload is checked against the schema of its type when `outcome` is `SUCCESS`, and against `FailureReply` when it is `FAILURE`.
- **A method that a local action calls** uses `@Transactional(propagation = Propagation.MANDATORY, noRollbackFor = RuleViolationException.class)`. The saga catches a `RuleViolationException` from a local action and compensates in the same transaction. Without `noRollbackFor`, the exception marks the transaction rollback-only, and the commit fails with `UnexpectedRollbackException`.
- **Failures.** `FailureClass` reads the exception and its causes, and decides what happens to the record:
  - `InvalidInputException`, `ResourceNotFoundException`, or `RuleViolationException`: the dead-letter topic `<topic>.dlq` at once.
  - Postgres or Kafka is unavailable (`ServiceUnavailableException`, a connection failure, or SQL state `08`, `53`, or `57P`): retries with back-off and no limit. The listener pauses during each back-off.
  - Any other exception: `HANDLER_MAX_ATTEMPTS` attempts, then the dead-letter topic.

  So throw the exception category that matches the problem. `MessageFailureLog` logs each retry and each dead letter once, so a handler does not log its own failure.

## Errors

- Name an exception after the problem, with the `Exception` suffix: `OrderNotFoundException`, `IllegalStateTransitionException`, `UnknownRestaurantException`.
- Every exception extends one category in `exception`, and carries a stable `code` such as `order.not_found`: `InvalidInputException` (400), `ResourceNotFoundException` (404), `ConflictException` (409), `RuleViolationException` (422), or `ServiceUnavailableException` (503).
- `ProblemDetailsWriter` builds every error body, also for the security errors that never reach the advice.
- A `@RestControllerAdvice` that extends `ResponseEntityExceptionHandler` turns exceptions into Spring's `ProblemDetail`.
- Each Problem Details response keeps the `code`, `correlationId`, and `errors[]` fields of the fixtures, because the API Gateway and the clients read them.
- An invalid request body gives `request.invalid` with field issues, sorted by pointer. Bean Validation reports all its issues in one response. Jackson stops at the first value that it cannot read (an unknown property, a wrong JSON type, a value that does not convert) and gives one issue for it. So validate a value with a Bean Validation constraint on a `String` when it must be reported together with the others, as `PlaceOrderRequest.restaurantId` does. A body that is not JSON, or whose root is not an object, gives `http.400`.
- Never swallow an exception. Never log an exception and then rethrow it.

## Comments

Names carry the meaning. Write a comment only for a reason that the code cannot show. No Javadoc on code that only Spring calls.

## Tests

The service has no unit or integration tests for now. Each phase checks its result by hand against the running system and the fixtures, with the Postman collection, Kafka UI, and `psql`.
