package com.ftgo.orderservice.restaurant.event;

import java.util.UUID;

public record RestaurantCreated(
  UUID restaurantId,
  String name,
  Address address,
  RestaurantMenu menu
) {}
