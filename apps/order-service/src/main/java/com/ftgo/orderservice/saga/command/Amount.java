package com.ftgo.orderservice.saga.command;

import com.ftgo.orderservice.money.Money;

public record Amount(int amount, String currency) {
  public static Amount of(Money money) {
    return new Amount(money.getAmount(), money.getCurrency());
  }
}
