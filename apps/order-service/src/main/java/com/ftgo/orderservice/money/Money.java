package com.ftgo.orderservice.money;

import com.ftgo.orderservice.exception.InvalidInputException;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Embeddable
@Getter
@EqualsAndHashCode
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Money {

  private static final Pattern CURRENCY_FORMAT = Pattern.compile("[A-Z]{3}");

  private int amount;

  @JdbcTypeCode(SqlTypes.CHAR)
  @Column(length = 3)
  private String currency;

  private Money(int amount, String currency) {
    this.amount = amount;
    this.currency = currency;
  }

  public static Money of(long amount, String currency) {
    if (amount < 0 || amount > Integer.MAX_VALUE) {
      throw new InvalidInputException(
        "money.invalid_amount",
        "A money amount must be a whole, non-negative number of minor units.",
        List.of()
      );
    }
    String normalized = currency.strip().toUpperCase(Locale.ROOT);
    if (!CURRENCY_FORMAT.matcher(normalized).matches()) {
      throw new InvalidInputException(
        "currency.invalid",
        "The currency must be a three-letter ISO 4217 code, for example USD.",
        List.of()
      );
    }
    return new Money((int) amount, normalized);
  }

  public Money add(Money other) {
    if (!currency.equals(other.currency)) {
      throw new CurrencyMismatchException(currency, other.currency);
    }
    return Money.of((long) amount + other.amount, currency);
  }

  public Money multiply(int quantity) {
    return Money.of((long) amount * quantity, currency);
  }
}
