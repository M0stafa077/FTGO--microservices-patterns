package com.ftgo.orderservice.order.entities;

import jakarta.persistence.Embeddable;
import jakarta.persistence.Embedded;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Embeddable
@Getter
@EqualsAndHashCode
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DeliveryInformation {

  @Embedded
  private Address address;

  private Instant time;

  private DeliveryInformation(Address address, Instant time) {
    this.address = address;
    this.time = time;
  }

  public static DeliveryInformation of(Address address, Instant time) {
    return new DeliveryInformation(address, time.truncatedTo(ChronoUnit.MILLIS));
  }

  public boolean isLaterThan(Instant moment) {
    return time.isAfter(moment);
  }
}
