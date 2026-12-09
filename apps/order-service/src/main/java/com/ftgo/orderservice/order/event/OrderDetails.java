package com.ftgo.orderservice.order.event;

import java.util.List;
import java.util.UUID;

public record OrderDetails(
  UUID consumerId,
  UUID restaurantId,
  List<LineItem> lineItems,
  Amount orderTotal
) {}
