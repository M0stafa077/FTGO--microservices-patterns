package com.ftgo.orderservice.money;

import com.ftgo.orderservice.exception.RuleViolationException;

public class CurrencyMismatchException extends RuleViolationException {

  public CurrencyMismatchException(String left, String right) {
    super(
      "money.currency_mismatch",
      "Amounts in " + left + " and " + right + " cannot be combined."
    );
  }
}
