package com.ftgo.orderservice.order.dtos;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record LineItemRequest(
  @NotNull @Pattern(regexp = "[a-z0-9-]{1,64}") String menuItemId,
  @NotNull @Min(1) @Max(100) Integer quantity
) {}
