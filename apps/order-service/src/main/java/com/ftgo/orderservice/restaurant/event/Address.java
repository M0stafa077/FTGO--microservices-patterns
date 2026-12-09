package com.ftgo.orderservice.restaurant.event;

import org.jspecify.annotations.Nullable;

public record Address(
  String street1,
  @Nullable String street2,
  String city,
  String state,
  String zip
) {}
