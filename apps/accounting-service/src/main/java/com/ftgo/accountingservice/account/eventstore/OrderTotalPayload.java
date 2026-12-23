package com.ftgo.accountingservice.account.eventstore;

import com.ftgo.accountingservice.money.Money;
import java.util.UUID;

record OrderTotalPayload(UUID orderId, Total orderTotal) {
  static OrderTotalPayload of(UUID orderId, Money amount) {
    return new OrderTotalPayload(orderId, new Total(amount.amount(), amount.currency()));
  }

  Money amount() {
    return new Money(orderTotal.amount(), orderTotal.currency());
  }

  record Total(long amount, String currency) {}
}
