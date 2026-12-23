package com.ftgo.accountingservice.config;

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
        "commands/ReverseAuthorization",
        "commands/ReviseAuthorization",
        "events/ConsumerCreated",
        "replies/AuthorizeReply",
        "replies/FailureReply",
        "replies/ReverseAuthorizationReply",
        "replies/ReviseAuthorizationReply"
      )
    );
  }
}
