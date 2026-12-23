package com.ftgo.accountingservice.account.eventstore;

import com.ftgo.accountingservice.account.domainevents.AccountAuthorized;
import com.ftgo.accountingservice.account.domainevents.AccountEvent;
import com.ftgo.accountingservice.account.domainevents.AuthorizationReversed;
import com.ftgo.accountingservice.account.domainevents.AuthorizationRevised;
import com.ftgo.accountingservice.account.entities.Account;
import com.ftgo.accountingservice.account.eventstore.generated.tables.records.AccountEventsRecord;
import com.ftgo.accountingservice.account.exceptions.InvalidAccountEventException;
import com.ftgo.platform.exception.FieldIssue;
import com.ftgo.platform.json.JsonSchema;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.jooq.JSONB;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Component
class AccountEventMapper {

  private final JsonMapper jsonMapper;
  private final Map<AccountEventType, JsonSchema> payloadSchemas;

  AccountEventMapper(JsonMapper jsonMapper) {
    this.jsonMapper = jsonMapper;
    this.payloadSchemas = Arrays.stream(AccountEventType.values()).collect(
      Collectors.toUnmodifiableMap(Function.identity(), type ->
        JsonSchema.load("accountevents/" + type.getStoredName() + ".json")
      )
    );
  }

  Account toAccount(List<AccountEventsRecord> stream) {
    AccountEventsRecord created = stream.getFirst();
    if (typeOf(created) != AccountEventType.ACCOUNT_CREATED) {
      throw new InvalidAccountEventException("An account stream must start with AccountCreated.");
    }
    validPayloadOf(created, AccountEventType.ACCOUNT_CREATED);

    List<AccountEvent> history = stream.stream().skip(1).map(this::toEvent).toList();
    return Account.replay(created.getAccountId(), occurredAtOf(created), history);
  }

  List<AccountEventsRecord> toNewRecords(Account account) {
    List<AccountEventsRecord> records = new ArrayList<>();
    int version = account.getVersion();
    if (version == 0) {
      version++;
      records.add(
        recordOf(
          account.getId(),
          version,
          AccountEventType.ACCOUNT_CREATED,
          Map.of(),
          account.getOpenedAt()
        )
      );
    }

    for (AccountEvent event : account.getNewEvents()) {
      version++;
      records.add(toRecord(account.getId(), version, event));
    }
    return records;
  }

  private AccountEvent toEvent(AccountEventsRecord row) {
    AccountEventType type = typeOf(row);
    return switch (type) {
      case ACCOUNT_CREATED -> throw invalid(row, "AccountCreated may only be the first event");
      case ACCOUNT_AUTHORIZED -> {
        OrderTotalPayload payload = payloadOf(row, type, OrderTotalPayload.class);
        yield new AccountAuthorized(payload.orderId(), payload.amount(), occurredAtOf(row));
      }
      case AUTHORIZATION_REVERSED -> {
        OrderPayload payload = payloadOf(row, type, OrderPayload.class);
        yield new AuthorizationReversed(payload.orderId(), occurredAtOf(row));
      }
      case AUTHORIZATION_REVISED -> {
        OrderTotalPayload payload = payloadOf(row, type, OrderTotalPayload.class);
        yield new AuthorizationRevised(payload.orderId(), payload.amount(), occurredAtOf(row));
      }
    };
  }

  private AccountEventsRecord toRecord(UUID accountId, int version, AccountEvent event) {
    UUID orderId = event.orderId();
    Instant occurredAt = event.occurredAt();
    return switch (event) {
      case AccountAuthorized authorized -> recordOf(
        accountId,
        version,
        AccountEventType.ACCOUNT_AUTHORIZED,
        OrderTotalPayload.of(orderId, authorized.amount()),
        occurredAt
      );
      case AuthorizationReversed reversed -> recordOf(
        accountId,
        version,
        AccountEventType.AUTHORIZATION_REVERSED,
        new OrderPayload(orderId),
        occurredAt
      );
      case AuthorizationRevised revised -> recordOf(
        accountId,
        version,
        AccountEventType.AUTHORIZATION_REVISED,
        OrderTotalPayload.of(orderId, revised.amount()),
        occurredAt
      );
    };
  }

  private AccountEventsRecord recordOf(
    UUID accountId,
    int version,
    AccountEventType type,
    Object payload,
    Instant occurredAt
  ) {
    return new AccountEventsRecord(
      accountId,
      version,
      type.getStoredName(),
      JSONB.valueOf(jsonMapper.writeValueAsString(payload)),
      occurredAt.atOffset(ZoneOffset.UTC)
    );
  }

  private <T> T payloadOf(AccountEventsRecord row, AccountEventType type, Class<T> payloadType) {
    return jsonMapper.treeToValue(validPayloadOf(row, type), payloadType);
  }

  private JsonNode validPayloadOf(AccountEventsRecord row, AccountEventType type) {
    JsonNode payload = jsonMapper.readTree(row.getPayload().data());
    List<FieldIssue> issues = schemaOf(type).issuesOf(payload);
    if (!issues.isEmpty()) {
      throw new InvalidAccountEventException(
        "Event %d of account %s does not match the %s schema.".formatted(
          row.getVersion(),
          row.getAccountId(),
          row.getType()
        ),
        issues
      );
    }
    return payload;
  }

  private JsonSchema schemaOf(AccountEventType type) {
    return Objects.requireNonNull(payloadSchemas.get(type));
  }

  private static AccountEventType typeOf(AccountEventsRecord row) {
    return AccountEventType.of(row.getType()).orElseThrow(() ->
      invalid(row, "\"" + row.getType() + "\" is not an account event")
    );
  }

  private static Instant occurredAtOf(AccountEventsRecord row) {
    return row.getOccurredAt().toInstant();
  }

  private static InvalidAccountEventException invalid(AccountEventsRecord row, String reason) {
    return new InvalidAccountEventException(
      "Event " + row.getVersion() + " of account " + row.getAccountId() + ": " + reason + "."
    );
  }
}
