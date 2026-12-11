package com.ftgo.orderservice.order.dtos;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

public record AddressRequest(
  @NotNull @Size(min = 1, max = 100) String street1,
  @Size(max = 100) @Nullable String street2,
  @NotNull @Size(min = 1, max = 100) String city,
  @NotNull @Size(min = 1, max = 100) String state,
  @NotNull @Size(min = 1, max = 20) String zip
) {}
