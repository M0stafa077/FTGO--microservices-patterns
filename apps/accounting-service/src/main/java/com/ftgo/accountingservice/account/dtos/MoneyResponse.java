package com.ftgo.accountingservice.account.dtos;

import com.ftgo.accountingservice.money.Money;

public record MoneyResponse(long amount, String currency) {
  public static MoneyResponse of(Money money) {
    return new MoneyResponse(money.amount(), money.currency());
  }
}
