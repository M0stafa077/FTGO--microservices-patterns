package com.ftgo.platform.messaging;

import com.ftgo.platform.exception.FieldIssue;
import com.ftgo.platform.json.JsonSchema;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

@Component
public class ContractSchemas {

  static final String FAILURE_REPLY = "FailureReply";

  private static final String PAYLOAD_INVALID = "The message payload is not valid.";
  private static final String ENVELOPE_INVALID = "The message envelope is not valid.";
  private static final String EVENT_HEADERS_LOCATION = "messaging/EventHeaders.json";
  private static final String COMMAND_HEADERS_LOCATION = "messaging/CommandHeaders.json";
  private static final String REPLY_HEADERS_LOCATION = "messaging/ReplyHeaders.json";
  private static final String REPLIES_FOLDER = "replies/";

  private final Map<String, JsonSchema> schemasByType;
  private final Set<String> replyTypes;
  private final JsonSchema eventHeaders;
  private final JsonSchema commandHeaders;
  private final JsonSchema replyHeaders;

  ContractSchemas(MessageContracts contracts) {
    this.schemasByType = contracts
      .schemaPaths()
      .stream()
      .collect(
        Collectors.toUnmodifiableMap(ContractSchemas::typeOf, path ->
          JsonSchema.load("contracts/" + path + ".json")
        )
      );

    this.replyTypes = contracts
      .schemaPaths()
      .stream()
      .filter(path -> path.startsWith(REPLIES_FOLDER))
      .map(ContractSchemas::typeOf)
      .filter(type -> !type.equals(FAILURE_REPLY))
      .collect(Collectors.toUnmodifiableSet());
    this.eventHeaders = JsonSchema.load(EVENT_HEADERS_LOCATION);
    this.commandHeaders = JsonSchema.load(COMMAND_HEADERS_LOCATION);
    this.replyHeaders = JsonSchema.load(REPLY_HEADERS_LOCATION);
  }

  public void validateEventHeaders(JsonNode headers) {
    check(eventHeaders, headers, ENVELOPE_INVALID);
  }

  public void validateCommandHeaders(JsonNode headers) {
    check(commandHeaders, headers, ENVELOPE_INVALID);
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
    JsonSchema schema = schemasByType.get(type);
    if (schema == null) {
      throw new IllegalArgumentException("No contract schema is loaded for " + type);
    }

    check(schema, payload, PAYLOAD_INVALID);
  }

  private static void check(JsonSchema schema, JsonNode value, String message) {
    List<FieldIssue> issues = schema.issuesOf(value);
    if (!issues.isEmpty()) {
      throw new InvalidMessageException(message, issues);
    }
  }

  private static String typeOf(String path) {
    return path.substring(path.lastIndexOf('/') + 1);
  }
}
