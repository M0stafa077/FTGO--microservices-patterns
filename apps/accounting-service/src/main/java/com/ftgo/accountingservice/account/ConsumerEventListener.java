package com.ftgo.accountingservice.account;

import com.ftgo.accountingservice.account.event.ConsumerCreated;
import com.ftgo.platform.messaging.MessageDispatcher;
import com.ftgo.platform.messaging.MessageHandler;
import java.util.List;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
class ConsumerEventListener {

  private static final String TOPIC = "consumer.events";

  private final MessageDispatcher dispatcher;
  private final List<MessageHandler<?>> handlers;

  ConsumerEventListener(MessageDispatcher dispatcher, AccountService accountService) {
    this.dispatcher = dispatcher;
    this.handlers = List.of(
      new MessageHandler<>("ConsumerCreated", ConsumerCreated.class, event ->
        accountService.openAccount(event.consumerId())
      )
    );
  }

  @KafkaListener(topics = TOPIC)
  public void receive(ConsumerRecord<String, String> record) {
    dispatcher.dispatch(record, handlers);
  }
}
