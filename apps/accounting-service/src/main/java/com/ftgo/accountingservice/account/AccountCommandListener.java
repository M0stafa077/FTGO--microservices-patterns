package com.ftgo.accountingservice.account;

import com.ftgo.accountingservice.account.command.AuthorizationPayload;
import com.ftgo.platform.messaging.CommandHandler;
import com.ftgo.platform.messaging.MessageDispatcher;
import java.util.List;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
class AccountCommandListener {

  private static final String TOPIC = "accounting-service.commands";

  private final MessageDispatcher dispatcher;
  private final List<CommandHandler<?>> handlers;

  AccountCommandListener(MessageDispatcher dispatcher, AccountService accountService) {
    this.dispatcher = dispatcher;
    this.handlers = List.of(
      new CommandHandler<>("Authorize", AuthorizationPayload.class, "AuthorizeReply", command ->
        accountService.authorize(
          command.consumerId(),
          command.orderId(),
          command.orderTotal().toMoney()
        )
      ),
      new CommandHandler<>(
        "ReverseAuthorization",
        AuthorizationPayload.class,
        "ReverseAuthorizationReply",
        command ->
          accountService.reverseAuthorization(
            command.consumerId(),
            command.orderId(),
            command.orderTotal().toMoney()
          )
      ),
      new CommandHandler<>(
        "ReviseAuthorization",
        AuthorizationPayload.class,
        "ReviseAuthorizationReply",
        command ->
          accountService.reviseAuthorization(
            command.consumerId(),
            command.orderId(),
            command.orderTotal().toMoney()
          )
      )
    );
  }

  @KafkaListener(topics = TOPIC)
  public void receive(ConsumerRecord<String, String> record) {
    dispatcher.dispatchCommand(record, handlers);
  }
}
