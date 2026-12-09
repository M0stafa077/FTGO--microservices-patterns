package com.ftgo.orderservice.order.event;

import java.util.UUID;

public record OrderCreated(
  UUID orderId,
  OrderDetails orderDetails,
  DeliveryAddress deliveryAddress,
  String restaurantName
) {}
