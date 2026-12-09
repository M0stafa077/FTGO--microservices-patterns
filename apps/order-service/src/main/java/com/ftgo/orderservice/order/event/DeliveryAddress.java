package com.ftgo.orderservice.order.event;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.jspecify.annotations.Nullable;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record DeliveryAddress(
  String street1,
  @Nullable String street2,
  String city,
  String state,
  String zip
) {}
