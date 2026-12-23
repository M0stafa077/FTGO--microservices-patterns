package com.ftgo.orderservice.config;

import com.ftgo.platform.messaging.MessageContracts;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class MessageContractsConfiguration {

  @Bean
  MessageContracts messageContracts() {
    return new MessageContracts(
      List.of(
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
      )
    );
  }
}
