package com.ftgo.orderservice.saga;

import com.ftgo.orderservice.messaging.MessageDispatcher;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class SagaReplyListener {

  private final MessageDispatcher dispatcher;
  private final SagaOrchestrator orchestrator;

  @KafkaListener(topics = SagaExecution.REPLY_TOPIC)
  public void receive(ConsumerRecord<String, String> record) {
    dispatcher.dispatchReply(record, orchestrator::handleReply);
  }
}
