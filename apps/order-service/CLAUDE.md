# Order Service (Java) — Engineering Standards

This is the FTGO Order Service, rebuilt in Java 21 and Spring Boot 4.2. It replaced the TypeScript Order Service, which phase 12.8 removed. The plan is `docs/order-service-java/plans/order-service-java.md`.

It is a standard Spring Boot application. Follow common Java and Spring practice, not the shape of the TypeScript services.

## Scope

**Read `libs/spring-platform/CLAUDE.md` first.** It holds the standards that all Java services share: configuration, null safety, Lombok, messaging, errors, comments, and tests. They apply here. This file adds only the rules of the Order Service.

Claude Code also loads the root `CLAUDE.md`. Its sections 1 to 13 do not apply here. The shared standards list the rules from it that still apply.

## The contract

The other services, the API Gateway, and the Order History Service must not notice the change from TypeScript to Java. Section 1.3 of the plan lists what must stay exactly the same: HTTP, Kafka topics, headers, keys, payloads, consumer groups, dead-letter topics, database tables, environment variable names, and health endpoints.

The fixtures in `docs/order-service-java/fixtures/` record how the TypeScript service behaved. They stay the reference for every detail. Compare every change that touches HTTP, Kafka, or the database with them.

## Build

Run every command from `apps/order-service`. Each one includes `libs/spring-platform`.

- `./gradlew build` compiles and checks the code and its format.
- `./gradlew spotlessApply` formats the code.
- `./gradlew bootRun` starts the service on port 8082. It reads the root `.env`, and a real environment variable wins over the file. Start the Consumer Service too: the service loads the access-token keys from its JWKS.

Gradle builds this service without pnpm. It has no `package.json`, and the root pnpm scripts do not call it.

## Package layout

Package by feature under `com.ftgo.orderservice`:

- `order`: `OrderState`, `OrderRepository`, `OrderService`, `OrderController`, `entities/` (`Order`, `OrderLineItem`, and the embeddables), `dtos/`, `exceptions/`, and `domainevents/`.
- `restaurant`: the restaurant replica, with `Restaurant`, `MenuItem`, `RestaurantRepository`, `RestaurantService`, and the event listener.
- `saga`: the saga orchestrator and its public API (`SagaDefinition`, `SagaStep`, `ParticipantCommand`, `LocalAction`, `SagaOrchestrator.start`). Each saga has its own package with its definition, data, and starter: `saga/createorder`, `saga/cancelorder`, and `saga/reviseorder`. The engine internals (`SagaExecution`, `SagaInstance`) stay package-private. `saga/command` holds the command payload records, and `saga/reply` the reply payload records.
- `money`: `Money`, which `restaurant` and `order` share.
- `config`: `MessageContractsConfiguration`, the list of contract schemas that this service sends or reads.

The cross-cutting parts (`messaging`, `exception`, `security`, `config`, and `observability`) come from `libs/spring-platform`.

## Entities and Lombok

- Use `@Getter` on entities, and `@NoArgsConstructor(access = AccessLevel.PROTECTED)` for the constructor JPA needs.
- Never use `@Data` on an entity. Its `equals`, `hashCode`, and `toString` break with JPA relations.
- No public setters on an entity. State changes go through methods that check the rules, such as `order.approve()` and `order.cancel()`.

## Persistence

- `Order`, `OrderLineItem`, and `Restaurant` are `@Entity` classes. `MenuItem`, `DeliveryInformation`, `Address`, and `Money` are `@Embeddable`.
- `Restaurant` keeps its menu as an `@ElementCollection` of `MenuItem` with an `@OrderColumn`. A revision sets a new list and never changes the old one. Hibernate then deletes the old rows before it inserts the new ones, so the `(restaurant_id, id)` and `(restaurant_id, position)` keys hold.
- Each aggregate has a `JpaRepository`: `OrderRepository` and `RestaurantRepository`.
- The outbox and the processed messages use `JdbcClient` in the library. `JpaTransactionManager` shares its connection with `JdbcClient`, so an aggregate and its messages commit together.
- Aggregate ids are `UUID` values that the code assigns. Never use `@GeneratedValue` on them, because other services use the order id.
- `@Version` maps the `version` column for optimistic locking. An entity with an assigned id and no `@Version` implements `Persistable`, like `Restaurant`. Otherwise `save` runs `merge` and reads the row before it inserts it.
- A request that changes an existing aggregate saves it with `saveAndFlush`, and turns `OptimisticLockingFailureException` into a `ConflictException`, such as `OrderChangedConcurrentlyException` (409 `aggregate.concurrent_modification`). The flush runs the version check inside the method, before `save` publishes the domain events, so a stale change starts no saga. A method that a saga step calls keeps `save`: the error handler retries the message after a version conflict.
- NullAway checks that the Lombok no-argument constructor of an entity or embeddable initializes every non-null field. It skips the check in a class where a field has a JPA annotation. So an `@Embeddable` such as `Address` marks its required fields `@Column(nullable = false)`.
- Flyway owns the schema. Hibernate only validates it (`ddl-auto=validate`), and `open-in-view` is off.
- Flyway creates the schema on a new `order_db`. On an `order_db` that the TypeScript migrations created, `V1` is the baseline, and `V3` drops their history tables `kysely_migration` and `kysely_migration_lock`.
- `Money` maps `amount` as an `int` and `currency` as `character(3)` (`@JdbcTypeCode(SqlTypes.CHAR)`), because the columns have those types. The owning class names the columns with `@AttributeOverride`, for example `price_amount` and `price_currency`.

## Domain events and sagas

- **Domain events.** An aggregate such as `Order` extends Spring Data's `AbstractAggregateRoot` and calls `registerEvent` in the method that changes it. `save` on its repository publishes the events. A plain `@EventListener` in the feature, such as `OrderEventPublisher`, turns each event into a message with `Outbox.append`. It runs inside `save`, so the message commits with the change. Never use `@TransactionalEventListener` for it: by default it runs after the commit. Every change to an order calls `save`, even when dirty checking would write the row anyway, because only `save` publishes the events.
- **Sagas.** A saga is a `SagaDefinition` bean in `saga`, with one `SagaStep` per step. A step sends a command with a `ParticipantCommand`, or runs a `LocalAction` that calls a service method. A feature never appends a command with `Outbox.append` by hand. An `@EventListener` in `saga` starts the saga with `SagaOrchestrator.start`, inside the `save` that publishes the domain event, as `CreateOrderSagaStarter` does. `SagaReplyListener` reads `order-service.saga-replies` with `MessageDispatcher.dispatchReply`, which takes every reply type. A reply payload is checked against the schema of its type when `outcome` is `SUCCESS`, and against `FailureReply` when it is `FAILURE`.
- **A method that a local action calls** uses `@Transactional(propagation = Propagation.MANDATORY, noRollbackFor = RuleViolationException.class)`. The saga catches a `RuleViolationException` from a local action and compensates in the same transaction. Without `noRollbackFor`, the exception marks the transaction rollback-only, and the commit fails with `UnexpectedRollbackException`.

## Request validation

`PlaceOrderRequest.restaurantId` is a `String` with a Bean Validation constraint, not a `UUID`. An invalid id is then reported together with the other field issues.
