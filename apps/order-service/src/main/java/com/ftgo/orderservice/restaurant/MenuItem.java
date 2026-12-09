package com.ftgo.orderservice.restaurant;

import com.ftgo.orderservice.exception.InvalidInputException;
import com.ftgo.orderservice.money.Money;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Embedded;
import java.util.List;
import java.util.regex.Pattern;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Embeddable
@Getter
@EqualsAndHashCode
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MenuItem {

  private static final Pattern ID_FORMAT = Pattern.compile("[a-z0-9-]{1,64}");
  private static final int NAME_MAX_LENGTH = 100;

  private String id;

  private String name;

  @Embedded
  @AttributeOverride(name = "amount", column = @Column(name = "price_amount"))
  @AttributeOverride(name = "currency", column = @Column(name = "price_currency"))
  private Money price;

  private MenuItem(String id, String name, Money price) {
    this.id = id;
    this.name = name;
    this.price = price;
  }

  public static MenuItem of(String id, String name, Money price) {
    if (!ID_FORMAT.matcher(id).matches()) {
      throw new InvalidInputException(
        "menu_item.invalid_id",
        "A menu item id must have 1 to 64 lowercase letters, digits, or hyphens.",
        List.of()
      );
    }
    String trimmed = name.strip();
    if (trimmed.isEmpty() || trimmed.length() > NAME_MAX_LENGTH) {
      throw new InvalidInputException(
        "menu_item.invalid_name",
        "A menu item name must have 1 to " + NAME_MAX_LENGTH + " characters.",
        List.of()
      );
    }
    return new MenuItem(id, trimmed, price);
  }
}
