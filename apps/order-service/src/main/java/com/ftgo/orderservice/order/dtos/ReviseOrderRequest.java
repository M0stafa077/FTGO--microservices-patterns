package com.ftgo.orderservice.order.dtos;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record ReviseOrderRequest(
  @NotNull @Size(min = 1, max = 50) List<@NotNull @Valid LineItemRequest> lineItems
) {}
