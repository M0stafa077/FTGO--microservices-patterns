package com.ftgo.orderservice.order.dtos;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
import java.util.List;

public record PlaceOrderRequest(
  @NotNull
  @Pattern(
    regexp = "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}",
    message = "must match format \"uuid\""
  )
  String restaurantId,
  @NotNull @Valid AddressRequest deliveryAddress,
  @NotNull OffsetDateTime deliveryTime,
  @NotNull @Size(min = 1, max = 50) List<@NotNull @Valid LineItemRequest> lineItems
) {}
