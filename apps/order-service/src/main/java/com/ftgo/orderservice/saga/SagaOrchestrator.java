package com.ftgo.orderservice.saga;

import com.ftgo.orderservice.messaging.IncomingReply;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class SagaOrchestrator {

  private final SagaInstanceRepository sagaInstanceRepository;
  private final SagaDefinitions definitions;
  private final SagaExecution execution;
  private final Clock clock;

  @Transactional(propagation = Propagation.MANDATORY)
  public <D> void start(SagaDefinition<D> definition, D data) {
    SagaInstance instance = SagaInstance.begin(
      definition.sagaType(),
      execution.writeData(data),
      clock.instant()
    );
    execution.run(definition, instance);
    sagaInstanceRepository.save(instance);
  }

  @Transactional(propagation = Propagation.MANDATORY)
  public void handleReply(IncomingReply reply) {
    SagaInstance instance = sagaInstanceRepository
      .findById(reply.sagaId())
      .orElseThrow(() -> new SagaNotFoundException(reply.sagaId()));
    if (!instance.isWaitingFor(reply.inReplyTo())) {
      log
        .atWarn()
        .addKeyValue("sagaId", reply.sagaId())
        .addKeyValue("inReplyTo", reply.inReplyTo())
        .addKeyValue("replyId", reply.messageId())
        .log("Reply ignored: the saga does not wait for it");
      return;
    }

    execution.acceptReply(definitions.get(instance.getSagaType()), instance, reply);
    sagaInstanceRepository.save(instance);
  }
}
