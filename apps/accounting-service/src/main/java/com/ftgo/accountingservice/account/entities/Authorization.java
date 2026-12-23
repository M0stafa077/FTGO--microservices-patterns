package com.ftgo.accountingservice.account.entities;

import com.ftgo.accountingservice.account.exceptions.AuthorizationAlreadyReversedException;
import com.ftgo.accountingservice.account.exceptions.AuthorizationMismatchException;
import com.ftgo.accountingservice.money.Money;
import java.util.UUID;

public record Authorization(UUID orderId, Money amount, boolean isReversed) {
  static Authorization granted(UUID orderId, Money amount) {
    return new Authorization(orderId, amount, false);
  }

  Authorization reversed() {
    return new Authorization(orderId, amount, true);
  }

  Authorization revisedTo(Money newAmount) {
    return new Authorization(orderId, newAmount, isReversed);
  }

  void verifyActive() {
    if (isReversed) {
      throw new AuthorizationAlreadyReversedException(orderId);
    }
  }

  void verifyAmount(Money expected) {
    if (!amount.equals(expected)) {
      throw new AuthorizationMismatchException(orderId);
    }
  }
}
