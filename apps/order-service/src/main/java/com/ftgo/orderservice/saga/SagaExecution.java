package com.ftgo.orderservice.saga;

import com.ftgo.orderservice.saga.reply.FailureReply;
import com.ftgo.platform.exception.RuleViolationException;
import com.ftgo.platform.messaging.IncomingReply;
import com.ftgo.platform.messaging.InvalidMessageException;
import com.ftgo.platform.messaging.Outbox;
import com.ftgo.platform.messaging.OutgoingMessage;
import com.ftgo.platform.messaging.ReplyOutcome;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.UnaryOperator;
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

      Optional<UUID> awaited = perform(definition, instance, step.get(), action);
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
      handleFailure(definition, instance, step, failureReasonOf(reply));
    }

    run(definition, instance);
  }

  <D> String writeData(D data) {
    return jsonMapper.writeValueAsString(data);
  }

  private <D> Optional<UUID> perform(
    SagaDefinition<D> definition,
    SagaInstance instance,
    SagaStep<D> step,
    SagaAction<D> action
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
      handleFailure(definition, instance, step, exception.getCode());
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

  private <D> void handleFailure(
    SagaDefinition<D> definition,
    SagaInstance instance,
    SagaStep<D> step,
    String reason
  ) {
    if (instance.isCompensating() || step.isRetriable()) {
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

    UnaryOperator<D> failureUpdate = step.failureUpdate();
    if (failureUpdate != null) {
      D data = failureUpdate.apply(readData(definition, instance));
      instance.replaceData(writeData(data), now());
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
