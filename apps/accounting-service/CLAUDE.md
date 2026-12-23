# Accounting Service (Java) — Engineering Standards

This is the FTGO Accounting Service, being rebuilt in Java 21 and Spring Boot 4.2. The TypeScript service in `apps/accounting-service-ts` is the reference until the rewrite ends. The plan is `docs/accounting-service-java/plans/accounting-service-java.md`.

## Scope

**Read `libs/spring-platform/CLAUDE.md` first.** It holds the standards that all Java services share: configuration, null safety, Lombok, messaging, errors, comments, and tests. They apply here. This file adds only the rules of the Accounting Service.

Claude Code also loads the root `CLAUDE.md`. Its sections 1 to 13 do not apply here. The shared standards list the rules from it that still apply.

## The contract

The other services and the API Gateway must not notice the change from TypeScript to Java. Section 2 of the plan lists what must stay exactly the same. The fixtures in `docs/accounting-service-java/fixtures/` record how the TypeScript service behaves. Compare every change that touches HTTP, Kafka, or the database with them.

## Build

Run every command from `apps/accounting-service`. Each one includes `libs/spring-platform`.

- `./gradlew build` generates the jOOQ classes, and then compiles and checks the code and its format.
- `./gradlew spotlessApply` formats the code.
- `./gradlew bootRun` starts the service on port 8085. It reads the root `.env`, and a real environment variable wins over the file. Start the Consumer Service too: the service loads the access-token keys from its JWKS.

**Do not start this service on `accounting_db` while the TypeScript service is still in use.** `V2` changes `outbox_messages`, and the TypeScript service then fails. Until phase 13.5, set `ACCOUNTING_DATABASE_URL` to a copy of the database.

## Package layout

Package by feature under `com.ftgo.accountingservice`:

- `account`: `AccountService`, `AccountController`, `entities/` (`Account`, `Authorization`), `domainevents/`, `eventstore/`, `dtos/`, and `exceptions/`.
- `money`: `Money`, with a `long` amount. The contract allows amounts up to 9007199254740991.
- `config`: `MessageContractsConfiguration`, the list of contract schemas that this service sends or reads.

## The account

- `Account` is a plain Java class, rebuilt from its events. It has no table row of its own, and it knows nothing about jOOQ or Spring.
- A command method checks the rules and records an event. Only `apply` changes the state, so a replay and a new command always give the same result.
- `AccountEvent` is a sealed interface. A `switch` over it has no `default`, so the compiler reports a missing event type.
- A repeated command with the same result records no event. Section 2.2 of the plan lists every case.

## The event store

- `AccountEventStore` reads one stream in version order and appends the new events. It never changes or deletes a stored event.
- The primary key (`account_id`, `version`) detects a concurrent change. The store turns it into `AccountChangedConcurrentlyException`.
- Each event type has a JSON Schema in `src/main/resources/accountevents/`. A stored event that does not match gives `account.invalid_event`. Stored events stay forever, so a schema change must still accept every old event.

## Persistence

- Queries use jOOQ through its `DSLContext`. There is no JPA, no Hibernate, and no Spring Data repository in this service.
- Flyway owns the schema. On an `accounting_db` that the TypeScript migrations created, `V1` is the baseline.
- jOOQ generates the table classes from the migration files, with no running database. The code goes to `build/generated-sources/jooq`, and never to Git.
- The generator reads only `account_events`. The library owns the messaging tables, so their SQL sits between `-- [jooq ignore start]` and `-- [jooq ignore stop]`. Keep a statement for `account_events` outside these markers.
- Generated types stay inside `account/eventstore`.
