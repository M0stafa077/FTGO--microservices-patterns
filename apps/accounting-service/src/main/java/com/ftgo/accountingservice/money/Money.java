package com.ftgo.accountingservice.money;

import com.ftgo.platform.exception.InvalidInputException;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

public record Money(long amount, String currency) {
  // The largest integer that the TypeScript services can hold without losing precision.
  private static final long MAX_AMOUNT = 9_007_199_254_740_991L;
  private static final Pattern CURRENCY_FORMAT = Pattern.compile("[A-Z]{3}");

  public Money {
    if (amount < 0 || amount > MAX_AMOUNT) {
      throw new InvalidInputException(
        "money.invalid_amount",
        "A money amount must be a whole, non-negative number of minor units.",
        List.of()
      );
    }
    currency = currency.strip().toUpperCase(Locale.ROOT);
    if (!CURRENCY_FORMAT.matcher(currency).matches()) {
      throw new InvalidInputException(
        "currency.invalid",
        "The currency must be a three-letter ISO 4217 code, for example USD.",
        List.of()
      );
    }
  }
}
