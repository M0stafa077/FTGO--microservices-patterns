package com.ftgo.accountingservice.account.command;

import com.ftgo.accountingservice.money.Money;

public record OrderTotal(long amount, String currency) {
  public Money toMoney() {
    return new Money(amount, currency);
  }
}
