package com.ftgo.orderservice.order.dtos;

import com.ftgo.orderservice.money.Money;

public record MoneyResponse(int amount, String currency) {
  public static MoneyResponse of(Money money) {
    return new MoneyResponse(money.getAmount(), money.getCurrency());
  }
}
