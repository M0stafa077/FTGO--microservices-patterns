package com.ftgo.orderservice.order.entities;

import com.ftgo.orderservice.exception.InvalidInputException;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.util.List;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;

@Embeddable
@Getter
@EqualsAndHashCode
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Address {

  private static final int LINE_MAX_LENGTH = 100;
  private static final int ZIP_MAX_LENGTH = 20;

  @Column(nullable = false)
  private String street1;

  private @Nullable String street2;

  @Column(nullable = false)
  private String city;

  @Column(nullable = false)
  private String state;

  @Column(nullable = false)
  private String zip;

  private Address(String street1, @Nullable String street2, String city, String state, String zip) {
    this.street1 = street1;
    this.street2 = street2;
    this.city = city;
    this.state = state;
    this.zip = zip;
  }

  public static Address of(
    String street1,
    @Nullable String street2,
    String city,
    String state,
    String zip
  ) {
    String secondLine = street2 == null ? "" : street2.strip();
    return new Address(
      field("street1", street1, LINE_MAX_LENGTH),
      secondLine.isEmpty() ? null : field("street2", secondLine, LINE_MAX_LENGTH),
      field("city", city, LINE_MAX_LENGTH),
      field("state", state, LINE_MAX_LENGTH),
      field("zip", zip, ZIP_MAX_LENGTH)
    );
  }

  private static String field(String name, String value, int maxLength) {
    String trimmed = value.strip();
    if (trimmed.isEmpty() || trimmed.length() > maxLength) {
      throw new InvalidInputException(
        "address.invalid",
        "The address " + name + " must have 1 to " + maxLength + " characters.",
        List.of()
      );
    }
    return trimmed;
  }
}
