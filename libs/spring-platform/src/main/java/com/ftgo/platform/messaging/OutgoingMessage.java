package com.ftgo.platform.messaging;

import java.util.Map;
import java.util.UUID;

public record OutgoingMessage(
  String topic,
  String key,
  String type,
  String contract,
  Map<String, String> headers,
  Object payload
) {
  public OutgoingMessage {
    headers = Map.copyOf(headers);
  }

  public static OutgoingMessage event(
    String topic,
    String type,
    String aggregateType,
    String aggregateId,
    Object payload
  ) {
    Map<String, String> headers = Map.of(
      HeaderName.AGGREGATE_TYPE.getValue(),
      aggregateType,
      HeaderName.AGGREGATE_ID.getValue(),
      aggregateId
    );
    return new OutgoingMessage(topic, aggregateId, type, type, headers, payload);
  }

  public static OutgoingMessage command(
    String topic,
    String type,
    String sagaType,
    UUID sagaId,
    String replyTo,
    Object payload
  ) {
    Map<String, String> headers = Map.of(
      HeaderName.SAGA_TYPE.getValue(),
      sagaType,
      HeaderName.SAGA_ID.getValue(),
      sagaId.toString(),
      HeaderName.REPLY_TO.getValue(),
      replyTo
    );
    return new OutgoingMessage(topic, sagaId.toString(), type, type, headers, payload);
  }

  static OutgoingMessage successReply(IncomingCommand<?> command, String type) {
    return reply(command, type, type, ReplyOutcome.SUCCESS, Map.of());
  }

  static OutgoingMessage failureReply(IncomingCommand<?> command, String type, String reason) {
    return reply(
      command,
      type,
      ContractSchemas.FAILURE_REPLY,
      ReplyOutcome.FAILURE,
      Map.of("reason", reason)
    );
  }

  private static OutgoingMessage reply(
    IncomingCommand<?> command,
    String type,
    String contract,
    ReplyOutcome outcome,
    Object payload
  ) {
    String sagaId = command.sagaId().toString();
    Map<String, String> headers = Map.of(
      HeaderName.SAGA_TYPE.getValue(),
      command.sagaType(),
      HeaderName.SAGA_ID.getValue(),
      sagaId,
      HeaderName.IN_REPLY_TO.getValue(),
      command.messageId().toString(),
      HeaderName.OUTCOME.getValue(),
      outcome.name()
    );
    return new OutgoingMessage(command.replyTo(), sagaId, type, contract, headers, payload);
  }
}
