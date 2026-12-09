package com.ftgo.orderservice.messaging;

import com.ftgo.orderservice.exception.FieldIssue;
import com.networknt.schema.Error;
import com.networknt.schema.Schema;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SchemaRegistryConfig;
import com.networknt.schema.SpecificationVersion;
import com.networknt.schema.path.PathType;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

@Component
public class ContractSchemas {

  private static final String PAYLOAD_INVALID = "The message payload is not valid.";
  private static final String ENVELOPE_INVALID = "The message envelope is not valid.";
  private static final String EVENT_HEADERS_LOCATION = "messaging/EventHeaders.json";
  private static final String REPLY_HEADERS_LOCATION = "messaging/ReplyHeaders.json";
  private static final String REPLIES_FOLDER = "replies/";
  private static final String FAILURE_REPLY = "FailureReply";

  private static final List<String> SCHEMA_PATHS = List.of(
    "commands/Authorize",
    "commands/BeginCancelTicket",
    "commands/BeginReviseTicket",
    "commands/CancelCreateTicket",
    "commands/ConfirmCancelTicket",
    "commands/ConfirmCreateTicket",
    "commands/ConfirmReviseTicket",
    "commands/CreateTicket",
    "commands/ReverseAuthorization",
    "commands/ReviseAuthorization",
    "commands/UndoBeginCancelTicket",
    "commands/UndoBeginReviseTicket",
    "commands/ValidateOrderByConsumer",
    "events/OrderAuthorized",
    "events/OrderCancelled",
    "events/OrderCreated",
    "events/OrderRejected",
    "events/OrderRevised",
    "events/RestaurantCreated",
    "events/RestaurantMenuRevised",
    "replies/AuthorizeReply",
    "replies/BeginCancelTicketReply",
    "replies/BeginReviseTicketReply",
    "replies/CancelCreateTicketReply",
    "replies/ConfirmCancelTicketReply",
    "replies/ConfirmCreateTicketReply",
    "replies/ConfirmReviseTicketReply",
    "replies/CreateTicketReply",
    "replies/FailureReply",
    "replies/ReverseAuthorizationReply",
    "replies/ReviseAuthorizationReply",
    "replies/UndoBeginCancelTicketReply",
    "replies/UndoBeginReviseTicketReply",
    "replies/ValidateOrderByConsumerReply"
  );

  private final Map<String, Schema> schemasByType;
  private final Set<String> replyTypes;
  private final Schema eventHeaders;
  private final Schema replyHeaders;

  ContractSchemas() {
    SchemaRegistry registry = schemaRegistry();
    this.schemasByType = SCHEMA_PATHS.stream().collect(
      Collectors.toUnmodifiableMap(ContractSchemas::typeOf, path ->
        load(registry, "contracts/" + path + ".json")
      )
    );

    this.replyTypes = SCHEMA_PATHS.stream()
      .filter(path -> path.startsWith(REPLIES_FOLDER))
      .map(ContractSchemas::typeOf)
      .filter(type -> !type.equals(FAILURE_REPLY))
      .collect(Collectors.toUnmodifiableSet());
    this.eventHeaders = load(registry, EVENT_HEADERS_LOCATION);
    this.replyHeaders = load(registry, REPLY_HEADERS_LOCATION);
  }

  public void validateEventHeaders(JsonNode headers) {
    check(eventHeaders, headers, ENVELOPE_INVALID);
  }

  public void validateReplyHeaders(JsonNode headers) {
    check(replyHeaders, headers, ENVELOPE_INVALID);
  }

  public void validateReply(String type, ReplyOutcome outcome, JsonNode payload) {
    if (!replyTypes.contains(type)) {
      throw new InvalidMessageException("The reply type " + type + " is not known.");
    }

    validate(outcome == ReplyOutcome.FAILURE ? FAILURE_REPLY : type, payload);
  }

  public void validate(String type, JsonNode payload) {
    Schema schema = schemasByType.get(type);
    if (schema == null) {
      throw new IllegalArgumentException("No contract schema is loaded for " + type);
    }

    check(schema, payload, PAYLOAD_INVALID);
  }

  private static void check(Schema schema, JsonNode value, String message) {
    List<Error> errors = schema.validate(value);
    if (!errors.isEmpty()) {
      throw new InvalidMessageException(
        message,
        errors.stream().map(ContractSchemas::issueOf).toList()
      );
    }
  }

  private static SchemaRegistry schemaRegistry() {
    SchemaRegistryConfig config = SchemaRegistryConfig.builder()
      .formatAssertionsEnabled(true)
      .locale(Locale.ENGLISH)
      .pathType(PathType.JSON_POINTER)
      .build();

    return SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12, builder ->
      builder.schemaRegistryConfig(config)
    );
  }

  private static Schema load(SchemaRegistry registry, String location) {
    try (InputStream stream = new ClassPathResource(location).getInputStream()) {
      return registry.getSchema(stream);
    } catch (IOException | RuntimeException exception) {
      throw new IllegalStateException(
        "Cannot load the schema " + location + " from the classpath",
        exception
      );
    }
  }

  private static String typeOf(String path) {
    return path.substring(path.lastIndexOf('/') + 1);
  }

  private static FieldIssue issueOf(Error error) {
    String location = "#" + error.getInstanceLocation();
    String property = error.getProperty();

    return switch (error.getKeyword()) {
      case "required" -> new FieldIssue(location + "/" + property, "is required");
      case "additionalProperties" -> new FieldIssue(location + "/" + property, "is not allowed");
      default -> new FieldIssue(location, error.getMessage());
    };
  }
}
