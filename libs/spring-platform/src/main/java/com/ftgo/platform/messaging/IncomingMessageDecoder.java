package com.ftgo.platform.messaging;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.apache.kafka.common.header.Headers;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectReader;
import tools.jackson.databind.json.JsonMapper;

@Component
class IncomingMessageDecoder {

  private final ContractSchemas schemas;
  private final JsonMapper jsonMapper;
  private final ObjectReader treeReader;

  IncomingMessageDecoder(ContractSchemas schemas, JsonMapper jsonMapper) {
    this.schemas = schemas;
    this.jsonMapper = jsonMapper;
    this.treeReader = jsonMapper
      .readerFor(JsonNode.class)
      .with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);
  }

  Optional<String> typeOf(ConsumerRecord<String, String> record) {
    return Optional.ofNullable(singleValueOf(record.headers(), HeaderName.TYPE.getValue()));
  }

  <T> IncomingMessage<T> decode(ConsumerRecord<String, String> record, Class<T> payloadType) {
    Map<String, String> headers = knownHeadersOf(record.headers());
    schemas.validateEventHeaders(jsonMapper.valueToTree(headers));

    String type = headerOf(headers, HeaderName.TYPE);
    JsonNode payload = parse(record.value());

    schemas.validate(type, payload);

    return new IncomingMessage<>(
      UUID.fromString(headerOf(headers, HeaderName.MESSAGE_ID)),
      type,
      headerOf(headers, HeaderName.CORRELATION_ID),
      map(payload, payloadType)
    );
  }

  <T> IncomingCommand<T> decodeCommand(
    ConsumerRecord<String, String> record,
    Class<T> payloadType
  ) {
    Map<String, String> headers = knownHeadersOf(record.headers());
    schemas.validateCommandHeaders(jsonMapper.valueToTree(headers));

    String type = headerOf(headers, HeaderName.TYPE);
    JsonNode payload = parse(record.value());

    schemas.validate(type, payload);

    return new IncomingCommand<>(
      UUID.fromString(headerOf(headers, HeaderName.MESSAGE_ID)),
      type,
      headerOf(headers, HeaderName.CORRELATION_ID),
      headerOf(headers, HeaderName.REPLY_TO),
      headerOf(headers, HeaderName.SAGA_TYPE),
      UUID.fromString(headerOf(headers, HeaderName.SAGA_ID)),
      map(payload, payloadType)
    );
  }

  IncomingReply decodeReply(ConsumerRecord<String, String> record) {
    Map<String, String> headers = knownHeadersOf(record.headers());
    schemas.validateReplyHeaders(jsonMapper.valueToTree(headers));

    String type = headerOf(headers, HeaderName.TYPE);
    ReplyOutcome outcome = ReplyOutcome.valueOf(headerOf(headers, HeaderName.OUTCOME));
    JsonNode payload = parse(record.value());

    schemas.validateReply(type, outcome, payload);

    return new IncomingReply(
      UUID.fromString(headerOf(headers, HeaderName.MESSAGE_ID)),
      type,
      headerOf(headers, HeaderName.CORRELATION_ID),
      headerOf(headers, HeaderName.SAGA_TYPE),
      UUID.fromString(headerOf(headers, HeaderName.SAGA_ID)),
      UUID.fromString(headerOf(headers, HeaderName.IN_REPLY_TO)),
      outcome,
      payload
    );
  }

  private static Map<String, String> knownHeadersOf(Headers headers) {
    Map<String, String> known = new LinkedHashMap<>();
    for (HeaderName name : HeaderName.values()) {
      String value = singleValueOf(headers, name.getValue());
      if (value != null) {
        known.put(name.getValue(), value);
      }
    }

    return known;
  }

  private static @Nullable String singleValueOf(Headers headers, String name) {
    @Nullable
    Header found = null;
    for (Header header : headers.headers(name)) {
      if (found != null) {
        return null;
      }

      found = header;
    }

    if (found == null || found.value() == null) {
      return null;
    }

    return new String(found.value(), StandardCharsets.UTF_8);
  }

  private static String headerOf(Map<String, String> headers, HeaderName name) {
    String value = headers.get(name.getValue());
    if (value == null) {
      throw new IllegalStateException("The validated envelope has no " + name.getValue());
    }

    return value;
  }

  private JsonNode parse(@Nullable String value) {
    if (value == null) {
      throw new InvalidMessageException("The message has no payload.");
    }

    try {
      JsonNode payload = treeReader.readValue(value);
      if (payload.isMissingNode()) {
        throw new InvalidMessageException("The message payload is not valid JSON.");
      }

      return payload;
    } catch (JacksonException exception) {
      throw new InvalidMessageException("The message payload is not valid JSON.", exception);
    }
  }

  private <T> T map(JsonNode payload, Class<T> payloadType) {
    try {
      return jsonMapper.treeToValue(payload, payloadType);
    } catch (JacksonException exception) {
      throw new InvalidMessageException("The message payload is not valid.", exception);
    }
  }
}
