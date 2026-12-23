package com.ftgo.accountingservice.account.dtos;

import com.ftgo.accountingservice.account.entities.Authorization;
import java.util.UUID;

public record AuthorizationResponse(UUID orderId, MoneyResponse amount, boolean isReversed) {
  public static AuthorizationResponse of(Authorization authorization) {
    return new AuthorizationResponse(
      authorization.orderId(),
      MoneyResponse.of(authorization.amount()),
      authorization.isReversed()
    );
  }
}
