package com.ftgo.orderservice.saga;

import com.ftgo.orderservice.exception.RuleViolationException;
import com.ftgo.orderservice.messaging.IncomingReply;
import com.ftgo.orderservice.messaging.InvalidMessageException;
import com.ftgo.orderservice.messaging.Outbox;
import com.ftgo.orderservice.messaging.OutgoingMessage;
import com.ftgo.orderservice.messaging.ReplyOutcome;
import com.ftgo.orderservice.saga.reply.FailureReply;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Slf4j
@Component
@RequiredArgsConstructor
class SagaExecution {

  static final String REPLY_TOPIC = "order-service.saga-replies";

  private final Outbox outbox;
  private final JsonMapper jsonMapper;
  private final Clock clock;

  <D> void run(SagaDefinition<D> definition, SagaInstance instance) {
    while (instance.isRunning()) {
      Optional<SagaStep<D>> step = stepAt(definition, instance);
      if (step.isEmpty()) {
        finish(instance);
        return;
      }

      SagaAction<D> action = step.get().actionFor(instance.isCompensating());
      if (action == null) {
        instance.moveOn(now());
        continue;
      }

      Optional<UUID> awaited = perform(definition, instance, action, step.get().isRetriable());
      if (awaited.isPresent()) {
        instance.waitFor(awaited.get(), now());
        logChange(instance, "Saga is waiting for a reply");
        return;
      }
    }
  }

  <D> void acceptReply(SagaDefinition<D> definition, SagaInstance instance, IncomingReply reply) {
    SagaStep<D> step = stepAt(definition, instance).orElseThrow(() ->
      new IllegalStateException(
        "Step " + instance.getCurrentStep() + " of " + definition.sagaType() + " does not exist"
      )
    );
    SagaAction<D> action = step.actionFor(instance.isCompensating());
    if (!(action instanceof ParticipantCommand<D> command)) {
      throw new IllegalStateException(
        "Step " + instance.getCurrentStep() + " of " + definition.sagaType() + " sends no command"
      );
    }

    if (reply.outcome() == ReplyOutcome.SUCCESS) {
      D data = applyReply(command.replyMapping(), readData(definition, instance), reply.payload());
      instance.replaceData(jsonMapper.writeValueAsString(data), now());
      instance.moveOn(now());
    } else {
      handleFailure(instance, failureReasonOf(reply), step.isRetriable());
    }

    run(definition, instance);
  }

  <D> String writeData(D data) {
    return jsonMapper.writeValueAsString(data);
  }

  private <D> Optional<UUID> perform(
    SagaDefinition<D> definition,
    SagaInstance instance,
    SagaAction<D> action,
    boolean retriable
  ) {
    D data = readData(definition, instance);
    try {
      return switch (action) {
        case LocalAction<D> local -> {
          local.work().accept(data);
          instance.moveOn(now());
          yield Optional.empty();
        }
        case ParticipantCommand<D> command -> Optional.of(send(instance, command, data));
      };
    } catch (RuleViolationException exception) {
      handleFailure(instance, exception.getCode(), retriable);
      return Optional.empty();
    }
  }

  private <D> UUID send(SagaInstance instance, ParticipantCommand<D> command, D data) {
    return outbox.append(
      OutgoingMessage.command(
        command.topic(),
        command.type(),
        instance.getSagaType(),
        instance.getId(),
        REPLY_TOPIC,
        command.payloadOf().apply(data)
      )
    );
  }

  private <D, R> D applyReply(@Nullable ReplyMapping<D, R> mapping, D data, JsonNode payload) {
    if (mapping == null) {
      return data;
    }
    return mapping.apply().apply(data, mapPayload(payload, mapping.replyType()));
  }

  private String failureReasonOf(IncomingReply reply) {
    return mapPayload(reply.payload(), FailureReply.class).reason();
  }

  private <T> T mapPayload(JsonNode payload, Class<T> type) {
    try {
      return jsonMapper.treeToValue(payload, type);
    } catch (JacksonException exception) {
      throw new InvalidMessageException("The reply payload is not valid.", exception);
    }
  }

  private void handleFailure(SagaInstance instance, String reason, boolean retriable) {
    if (instance.isCompensating() || retriable) {
      instance.fail(reason, now());
      log
        .atError()
        .addKeyValue("sagaType", instance.getSagaType())
        .addKeyValue("sagaId", instance.getId())
        .addKeyValue("step", instance.getCurrentStep())
        .addKeyValue("compensating", instance.isCompensating())
        .addKeyValue("reason", reason)
        .log("Saga failed and needs an operator");
      return;
    }

    instance.startCompensating(now());
    log
      .atInfo()
      .addKeyValue("sagaType", instance.getSagaType())
      .addKeyValue("sagaId", instance.getId())
      .addKeyValue("step", instance.getCurrentStep())
      .addKeyValue("compensating", instance.isCompensating())
      .addKeyValue("reason", reason)
      .log("Saga is compensating");
  }

  private void finish(SagaInstance instance) {
    if (instance.isCompensating()) {
      instance.finishCompensation(now());
      logChange(instance, "Saga compensated");
      return;
    }

    instance.complete(now());
    logChange(instance, "Saga completed");
  }

  private static <D> Optional<SagaStep<D>> stepAt(
    SagaDefinition<D> definition,
    SagaInstance instance
  ) {
    List<SagaStep<D>> steps = definition.steps();
    int index = instance.getCurrentStep();
    if (index < 0 || index >= steps.size()) {
      return Optional.empty();
    }
    return Optional.of(steps.get(index));
  }

  private <D> D readData(SagaDefinition<D> definition, SagaInstance instance) {
    return jsonMapper.readValue(instance.getData(), definition.dataType());
  }

  private Instant now() {
    return clock.instant();
  }

  private static void logChange(SagaInstance instance, String message) {
    log
      .atInfo()
      .addKeyValue("sagaType", instance.getSagaType())
      .addKeyValue("sagaId", instance.getId())
      .addKeyValue("step", instance.getCurrentStep())
      .addKeyValue("compensating", instance.isCompensating())
      .log(message);
  }
}
